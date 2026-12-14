/*
 * Copyright 2023-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.ai.agent.chatclient2;

import java.util.List;

import org.jspecify.annotations.Nullable;
import reactor.core.publisher.Flux;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ModelExecutionContext;
import org.springframework.ai.agent.tools.ToolsContext;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.springframework.util.Assert;

/**
 * An advisor that replaces the {@link ToolCallback}s of the incoming prompt options with
 * callbacks that delegate their execution to a {@link ToolsContext}.
 * <p>
 * The tool definitions seen by the model are left untouched.
 */
public class ToolsContextAdvisor implements CallAdvisor, StreamAdvisor {

	/**
	 * The default order of this advisor, just before the tool calling loop.
	 */
	public static final int DEFAULT_ORDER = ToolCallingAdvisor.DEFAULT_ORDER - 100;

	private final ModelExecutionContext executionContext;

	public ToolsContextAdvisor(ModelExecutionContext executionContext) {
		Assert.notNull(executionContext, "executionContext must not be null");
		this.executionContext = executionContext;
	}

	@Override
	public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
		return chain.nextCall(replaceTools(request));
	}

	@Override
	public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
		return Flux.defer(() -> chain.nextStream(replaceTools(request)));
	}

	@Override
	public String getName() {
		return "agent-tools-context";
	}

	@Override
	public int getOrder() {
		return DEFAULT_ORDER;
	}

	private ChatClientRequest replaceTools(ChatClientRequest request) {
		Prompt prompt = request.prompt();
		if (!(prompt.getOptions() instanceof ToolCallingChatOptions options) || options.getToolCallbacks() == null) {
			return request;
		}
		List<ToolCallback> delegating = options.getToolCallbacks()
			.stream()
			.<ToolCallback>map(callback -> new ToolsContextToolCallback(callback, this.executionContext))
			.toList();
		ToolCallingChatOptions advised = options.mutate().toolCallbacks(delegating).build();
		return request.mutate().prompt(prompt.mutate().chatOptions(advised).build()).build();
	}

	private static final class ToolsContextToolCallback implements ToolCallback {

		private final ToolCallback original;

		private final ModelExecutionContext executionContext;

		private ToolsContextToolCallback(ToolCallback original, ModelExecutionContext executionContext) {
			this.original = original;
			this.executionContext = executionContext;
		}

		@Override
		public ToolDefinition getToolDefinition() {
			return this.original.getToolDefinition();
		}

		@Override
		public ToolMetadata getToolMetadata() {
			return this.original.getToolMetadata();
		}

		@Override
		public String call(String toolInput) {
			return call(toolInput, null);
		}

		@Override
		public String call(String toolInput, @Nullable ToolContext toolContext) {
			AssistantMessage.ToolCall toolCall = new AssistantMessage.ToolCall("", "function",
					getToolDefinition().name(), toolInput);
			return this.executionContext.getToolsContext().executeToolCall(toolCall, this.executionContext).result();
		}

	}

}

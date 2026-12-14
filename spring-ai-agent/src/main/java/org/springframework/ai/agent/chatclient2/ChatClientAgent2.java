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

import java.util.ArrayList;
import java.util.List;

import io.micrometer.observation.ObservationRegistry;
import org.jspecify.annotations.Nullable;

import org.springframework.ai.agent.AbstractAgent;
import org.springframework.ai.agent.AbstractAgentBuilder;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ExecutionPipeline;
import org.springframework.ai.agent.ModelExecutionContext;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.model.ModelAccessor;
import org.springframework.ai.agent.model.SimpleModelAccessor;
import org.springframework.ai.agent.tools.ToolsContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.util.Assert;

public class ChatClientAgent2 extends AbstractAgent<String, String> {

	private final ChatClient chatClient;

	private final ModelAccessor modelAccessor;

	private final ToolsContext toolsContext;

	private final @Nullable String instructions = null;

	private final List<ToolCallback> forwardingTCB = new ArrayList<>();

	private final ExecutionContextToolCallingManager toolCallingManager;

	protected ChatClientAgent2(ChatClientAgentBuilder2 builder) {
		super(builder, ParameterizedTypeReference.forType(String.class),
				ParameterizedTypeReference.forType(String.class));

		this.modelAccessor = new SimpleModelAccessor(builder.chatModel);
		this.toolsContext = new ToolsContext(builder.toolCallbacks);

		this.toolCallingManager = new ExecutionContextToolCallingManager(this.toolsContext);
		var tca = ToolCallingAdvisor.builder().toolCallingManager(toolCallingManager);
		this.chatClient = ChatClient.builder(builder.chatModel, ObservationRegistry.NOOP, null, null, tca).build();

	}

	@Override
	protected ExecutionContext createRootContext(RunIdentification runId, ExecutionPipeline pipeline,
			boolean modelStreaming) {
		return ModelExecutionContext.root(runId, pipeline, modelStreaming, this.modelAccessor, this.toolsContext,
				this.instructions);
	}

	@Override
	protected String execute(String input, ExecutionContext context) {

		try {
			this.toolCallingManager.ectl.set(context);
			String nonNullResult = this.chatClient.prompt(input) //
				.advisors(new ExecutionContextCallAdvisor((ModelExecutionContext) context)) //
				.tools(this.toolsContext.getToolCallbacks())
				.call()
				.content();
			Assert.notNull(nonNullResult, "boom");
			return nonNullResult;
		}
		finally {
			this.toolCallingManager.ectl.remove();
		}

	}

	public static ChatClientAgentBuilder2 builder(ChatModel chatModel) {
		return new ChatClientAgentBuilder2(chatModel);
	}

}

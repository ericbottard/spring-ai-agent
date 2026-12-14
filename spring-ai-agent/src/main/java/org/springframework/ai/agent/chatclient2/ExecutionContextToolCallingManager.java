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
import java.util.Objects;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.tools.ToolsContext;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;

public class ExecutionContextToolCallingManager implements ToolCallingManager {

	private final ToolsContext toolsContext;

	public ThreadLocal<ExecutionContext> ectl = new InheritableThreadLocal<>();

	public ExecutionContextToolCallingManager(ToolsContext toolsContext) {
		this.toolsContext = toolsContext;
	}

	@Override
	public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
		Assert.notNull(chatOptions, "chatOptions cannot be null");

		List<ToolCallback> toolCallbacks = new ArrayList<>(
				!CollectionUtils.isEmpty(chatOptions.getToolCallbacks()) ? chatOptions.getToolCallbacks() : List.of());

		return toolCallbacks.stream().map(ToolCallback::getToolDefinition).toList();
	}

	@Override
	public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
		List<ToolCall> toolCalls = Objects.requireNonNull(chatResponse.getResult()).getOutput().getToolCalls();

		List<ToolResponse> responses = toolCalls.stream()
				.map(toolCall -> this.toolsContext.executeToolCall(toolCall, this.ectl.get()))
				.map(tr -> new ToolResponse(tr.id(), tr.name(), tr.result()))
				.toList();

		return ToolExecutionResult.builder()
				.returnDirect(false)
				.conversationHistory(List.of(ToolResponseMessage.builder().responses(responses).build()))
				.build();
	}
}

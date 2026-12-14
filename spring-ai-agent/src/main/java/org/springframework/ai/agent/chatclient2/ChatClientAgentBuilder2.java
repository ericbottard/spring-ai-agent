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

import org.springframework.ai.agent.AbstractAgentBuilder;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.DefaultChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.DirectFieldAccessor;
import org.springframework.util.Assert;

public class ChatClientAgentBuilder2 extends AbstractAgentBuilder<ChatClientAgentBuilder2> {

	protected final ChatModel chatModel;

	protected final List<ToolCallback> toolCallbacks = new ArrayList<>();

	 ChatClientAgentBuilder2(ChatClient chatClient, ChatModel chatModel) {
		this.chatModel = chatModel;
	}

	 ChatClientAgentBuilder2(ChatClient chatClient) {
			this(chatClient, extractChatModel(chatClient));
	}

	private static ChatModel extractChatModel(ChatClient chatClient) {
		DirectFieldAccessor dfa = new DirectFieldAccessor(chatClient);
		Object propertyValue = dfa.getPropertyValue("defaultChatClientRequest.chatModel");
		Assert.notNull(propertyValue, "unabe to infer ChatModel from provided chatClient, please provide one when creating this builder");
		return (ChatModel) propertyValue;
	}

	/**
	 * Variant of {@link #toolCallbacks(List)} with varargs.
	 */
	public ChatClientAgentBuilder2 toolCallbacks(ToolCallback... toolCallbacks) {
		return toolCallbacks(List.of(toolCallbacks));
	}

	/**
	 * Add tools the model can request, executed by the graph.
	 */
	public ChatClientAgentBuilder2 toolCallbacks(List<ToolCallback> toolCallbacks) {
		this.toolCallbacks.addAll(toolCallbacks);
		return self();
	}

	/**
	 * Add the {@link org.springframework.ai.tool.annotation.Tool @Tool} annotated methods
	 * of the given objects as tools.
	 */
	public ChatClientAgentBuilder2 tools(Object... toolObjects) {
		return toolCallbacks(ToolCallbacks.from(toolObjects));
	}

	public ChatClientAgent2 build() {
		return new ChatClientAgent2(this);
	}

}

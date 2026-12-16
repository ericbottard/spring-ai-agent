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
import java.util.function.Function;

import org.springframework.ai.agent.AbstractAgentBuilder;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.DirectFieldAccessor;
import org.springframework.util.Assert;

/**
 * Builder for {@link ChatClientAgent2}.
 *
 * @param <I> the agent input type
 * @param <O> the agent output type
 */
public class ChatClientAgentBuilder2<I, O> extends AbstractAgentBuilder<ChatClientAgentBuilder2<I, O>> {

	protected final ChatClient chatClient;

	protected final ChatModel chatModel;

	protected final List<ToolCallback> toolCallbacks = new ArrayList<>();

	protected final Class<I> inputType;

	protected final Function<I, Prompt> toPrompt;

	protected final Class<O> outputType;

	@SuppressWarnings("unchecked")
	ChatClientAgentBuilder2(ChatClient chatClient, ChatModel chatModel) {
		this.chatClient = chatClient;
		this.chatModel = chatModel;
		this.inputType = (Class<I>) String.class;
		this.toPrompt = (Function<I, Prompt>) (Function<String, Prompt>) s -> Prompt.builder().content(s).build();
		this.outputType = (Class<O>) String.class;
	}

	ChatClientAgentBuilder2(ChatClient chatClient) {
		this(chatClient, extractChatModel(chatClient));
	}

	private ChatClientAgentBuilder2(ChatClientAgentBuilder2<?, ?> other, Class<I> inputType,
			Function<I, Prompt> toPrompt, Class<O> outputType) {
		super(other);
		this.chatClient = other.chatClient;
		this.chatModel = other.chatModel;
		this.toolCallbacks.addAll(other.toolCallbacks);
		this.inputType = inputType;
		this.toPrompt = toPrompt;
		this.outputType = outputType;
	}

	private static ChatModel extractChatModel(ChatClient chatClient) {
		DirectFieldAccessor dfa = new DirectFieldAccessor(chatClient);
		Object propertyValue = dfa.getPropertyValue("defaultChatClientRequest.chatModel");
		Assert.notNull(propertyValue,
				"unabe to infer ChatModel from provided chatClient, please provide one when creating this builder");
		return (ChatModel) propertyValue;
	}

	public <O2> ChatClientAgentBuilder2<I, O2> outputType(Class<O2> outputType) {
		Assert.notNull(outputType, "outputType must not be null");
		return new ChatClientAgentBuilder2<>(this, this.inputType, this.toPrompt, outputType);
	}

	public ChatClientAgentBuilder2<Prompt, O> promptInput() {
		return new ChatClientAgentBuilder2<>(this, Prompt.class, Function.identity(), this.outputType);
	}

	public ChatClientAgentBuilder2<I, O> toolCallbacks(ToolCallback... toolCallbacks) {
		return toolCallbacks(List.of(toolCallbacks));
	}

	public ChatClientAgentBuilder2<I, O> toolCallbacks(List<ToolCallback> toolCallbacks) {
		this.toolCallbacks.addAll(toolCallbacks);
		return self();
	}

	public ChatClientAgentBuilder2<I, O> tools(Object... toolObjects) {
		return toolCallbacks(ToolCallbacks.from(toolObjects));
	}

	/**
	 * Build the agent.
	 */
	public Agent<I, O> build() {
		return new ChatClientAgent2<>(this);
	}

}

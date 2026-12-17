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

package org.springframework.ai.agent.chatclient;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import tools.jackson.databind.json.JsonMapper;

import org.springframework.ai.agent.AbstractAgentBuilder;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.DirectFieldAccessor;
import org.springframework.util.Assert;

public class ChatClientAgentBuilder<I, O> extends AbstractAgentBuilder<ChatClientAgentBuilder<I, O>> {

	protected final ChatClient chatClient;

	protected final ChatModel chatModel;

	protected final List<ToolCallback> toolCallbacks = new ArrayList<>();

	protected final Class<I> inputType;

	protected final Function<I, Prompt> toPrompt;

	protected final Class<O> outputType;

	@SuppressWarnings("unchecked")
	ChatClientAgentBuilder(ChatClient chatClient, ChatModel chatModel) {
		this.chatClient = chatClient;
		this.chatModel = chatModel;
		this.inputType = (Class<I>) String.class;
		this.toPrompt = (Function<I, Prompt>) (Function<String, Prompt>) s -> Prompt.builder().content(s).build();
		this.outputType = (Class<O>) String.class;
		this.toolCallbacks.addAll(extractToolCallbacks(chatClient));
	}

	ChatClientAgentBuilder(ChatClient chatClient) {
		this(chatClient, extractChatModel(chatClient));
	}

	private ChatClientAgentBuilder(ChatClientAgentBuilder<?, ?> other, Class<I> inputType, Function<I, Prompt> toPrompt,
			Class<O> outputType) {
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
				"unable to infer ChatModel from provided chatClient, please provide one when creating this builder");
		return (ChatModel) propertyValue;
	}

	private Collection<? extends ToolCallback> extractToolCallbacks(ChatClient chatClient) {
		DirectFieldAccessor dfa = new DirectFieldAccessor(chatClient);
		var propertyValue = dfa.getPropertyValue("defaultChatClientRequest.toolCallbacks");
		Assert.notNull(propertyValue,
				"unable to infer ChatModel from provided chatClient, please provide one when creating this builder");
		return (Collection<? extends ToolCallback>) propertyValue;
	}

	public <O2> ChatClientAgentBuilder<I, O2> outputType(Class<O2> outputType) {
		Assert.notNull(outputType, "outputType must not be null");
		return new ChatClientAgentBuilder<>(this, this.inputType, this.toPrompt, outputType);
	}

	/**
	 * Return a new builder taking an input of the given type, preserving the other
	 * settings, a {@code String} being sent as is, and any other input serialized as
	 * JSON, the instructions of the client describing what to do with it.
	 * @see #inputType(Class, Function)
	 */
	public <I2> ChatClientAgentBuilder<I2, O> inputType(Class<I2> inputType) {
		return inputType(inputType,
				input -> (input instanceof String text ? text : JsonMapper.shared().writeValueAsString(input)));
	}

	/**
	 * Return a new builder taking an input of the given type, preserving the other
	 * settings, the user message being the text created by {@code inputMapper} from the
	 * input.
	 * @param inputType the input type of the agent
	 * @param inputMapper the function creating the text of the user message from the
	 * input
	 */
	public <I2> ChatClientAgentBuilder<I2, O> inputType(Class<I2> inputType, Function<I2, String> inputMapper) {
		Assert.notNull(inputType, "inputType must not be null");
		Assert.notNull(inputMapper, "inputMapper must not be null");
		return new ChatClientAgentBuilder<>(this, inputType,
				input -> Prompt.builder().content(inputMapper.apply(input)).build(), this.outputType);
	}

	public ChatClientAgentBuilder<Prompt, O> promptInput() {
		return new ChatClientAgentBuilder<>(this, Prompt.class, Function.identity(), this.outputType);
	}

	public ChatClientAgentBuilder<I, O> toolCallbacks(ToolCallback... toolCallbacks) {
		return toolCallbacks(List.of(toolCallbacks));
	}

	public ChatClientAgentBuilder<I, O> toolCallbacks(List<ToolCallback> toolCallbacks) {
		this.toolCallbacks.addAll(toolCallbacks);
		return self();
	}

	public ChatClientAgentBuilder<I, O> tools(Object... toolObjects) {
		return toolCallbacks(ToolCallbacks.from(toolObjects));
	}

	/**
	 * Build the agent.
	 */
	public Agent<I, O> build() {
		return new ChatClientAgent<>(this);
	}

}

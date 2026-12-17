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

import java.util.Objects;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import org.springframework.ai.agent.AbstractAgent;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ExecutionContextPropagation;
import org.springframework.ai.agent.ExecutionPipeline;
import org.springframework.ai.agent.ModelExecutionContext;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.model.ModelAccessor;
import org.springframework.ai.agent.model.SimpleModelAccessor;
import org.springframework.ai.agent.tools.ToolsContext;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.CallResponseSpec;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.util.Assert;

/**
 * {@link Agent} backed by a {@link ChatClient}, aiming to replace
 * {@link org.springframework.ai.agent.chatclient.ChatClientAgent}.
 *
 * @param <I> the agent input type
 * @param <O> the agent output type
 */
public class ChatClientAgent<I, O> extends AbstractAgent<I, O> {

	private final ChatClient chatClient;

	private final ModelAccessor modelAccessor;

	private final ToolsContext toolsContext;

	private final @Nullable String instructions = null;

	// Not wired yet: the input to prompt conversion and the output type are only stored
	private final Function<I, Prompt> toPrompt;

	private final Class<O> outputType;

	private final @Nullable BeanOutputConverter<O> converter;

	protected ChatClientAgent(ChatClientAgentBuilder<I, O> builder) {
		super(builder, ParameterizedTypeReference.forType(builder.inputType),
				ParameterizedTypeReference.forType(builder.outputType));
		this.toPrompt = builder.toPrompt;
		this.outputType = builder.outputType;

		this.modelAccessor = new SimpleModelAccessor(builder.chatModel);
		this.toolsContext = new ToolsContext(builder.toolCallbacks);

		this.chatClient = ChatClient.builder(builder.chatModel).build();
		this.converter = String.class.equals(this.outputType) ? null : new BeanOutputConverter<>(this.outputType);
	}

	@Override
	protected ExecutionContext createRootContext(RunIdentification runId, ExecutionPipeline pipeline,
			boolean modelStreaming) {
		return ModelExecutionContext.root(runId, pipeline, modelStreaming, this.modelAccessor, this.toolsContext,
				this.instructions);
	}

	@Override
	protected ExecutionContext createNestedContext(ExecutionContext parentContext, ExecutionPipeline pipeline,
			String name, ExecutionContextPropagation propagation) {
		return ModelExecutionContext.nested(parentContext, pipeline, name, propagation, this.modelAccessor,
				this.toolsContext, this.instructions);
	}

	@Override
	protected O execute(I input, ExecutionContext context) {
		Prompt prompt = this.toPrompt.apply(input);

		CallResponseSpec call = this.chatClient.prompt(prompt) //
			.advisors(new ExecutionContextCallAdvisor((ModelExecutionContext) context),
					new ToolsContextAdvisor((ModelExecutionContext) context)) //
			.tools(this.toolsContext.getToolCallbacks())
			.call();

		if (String.class.equals(this.outputType)) {
			return (O) Objects.requireNonNull(call.content());
		}
		else {
			Assert.notNull(this.converter, "should not be null by construction");
			return Objects.requireNonNull(call.responseEntity(this.converter).entity());
		}
	}

	public static Agent<String, String> of(ChatClient chatClient) {
		return builder(chatClient).build();
	}

	public static <O> Agent<String, O> of(ChatClient chatClient, Class<O> outputType) {
		return builder(chatClient).outputType(outputType).build();
	}

	public static ChatClientAgentBuilder<String, String> builder(ChatClient chatClient, ChatModel chatModel) {
		return new ChatClientAgentBuilder<>(chatClient, chatModel);
	}

	public static ChatClientAgentBuilder<String, String> builder(ChatClient chatClient) {
		return new ChatClientAgentBuilder<>(chatClient);
	}

}

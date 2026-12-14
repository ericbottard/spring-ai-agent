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

package org.springframework.ai.agent.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient2.ChatClientModelAgent;
import org.springframework.ai.agent.model.ModelCallInterceptor;
import org.springframework.ai.agent.model.ModelEvent.ModelCallStartedEvent;
import org.springframework.ai.agent.model.ModelListener;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.support.ToolCallbacks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests of {@link ChatClientModelAgent}.
 *
 * @author Eric Bottard
 */
class ChatClientModelAgentTests {

	@Test
	void answersThroughTheChatClient() {
		ScriptedChatModel chatModel = new ScriptedChatModel().reply("Hello!");
		Agent<String, String> agent = ChatClientModelAgent.builder(chatModel)
			.instructions("Be nice")
			.chatClient(client -> client.defaultSystem("Be brief"))
			.build();

		assertThat(agent.result("Hi").output()).isEqualTo("Hello!");
		assertThat(chatModel.getPrompts()).singleElement()
			.satisfies(prompt -> assertThat(prompt.getContents()).contains("Be nice", "Be brief", "Hi"));
	}

	@Test
	void modelAndToolCallsGoThroughTheContext() {
		ScriptedChatModel chatModel = new ScriptedChatModel().replyWithToolCall("getWeather", "{\"city\":\"Paris\"}")
			.reply("Sunny in Paris");
		WeatherTools weatherTools = new WeatherTools();
		List<String> modelCallPaths = new ArrayList<>();
		AtomicInteger interceptedCalls = new AtomicInteger();
		Agent<String, String> agent = ChatClientModelAgent.builder(chatModel)
			.tools(weatherTools)
			.listener(new ModelListener() {

				@Override
				public void onModelCallStarted(ModelCallStartedEvent event) {
					modelCallPaths.add(event.path());
				}

			})
			.interceptor((ModelCallInterceptor) (jp, prompt, context) -> {
				interceptedCalls.incrementAndGet();
				return jp.proceed(prompt, context);
			})
			.build();

		assertThat(agent.result("Weather in Paris?").output()).isEqualTo("Sunny in Paris");
		assertThat(weatherTools.invocations).hasValue(1);
		assertThat(modelCallPaths).hasSize(2);
		assertThat(interceptedCalls).hasValue(2);
	}

	@Test
	void toolsSetOnTheChatClientAreRejected() {
		ScriptedChatModel chatModel = new ScriptedChatModel().reply("unused");
		Agent<String, String> agent = ChatClientModelAgent.builder(chatModel)
			.chatClient(client -> client.defaultToolCallbacks(ToolCallbacks.from(new WeatherTools())))
			.build();

		assertThatThrownBy(() -> agent.result("Hi")).hasStackTraceContaining("must be set on its builder");
	}

}

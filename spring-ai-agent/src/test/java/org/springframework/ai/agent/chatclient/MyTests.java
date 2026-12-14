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

import java.util.UUID;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentListener;
import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.chatclient2.ChatClientAgent2;
import org.springframework.ai.agent.model.ModelAccessor;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.method.MethodToolCallback;

public class MyTests {

	static class LoggingAdvisor implements CallAdvisor {

		private final String what;

		LoggingAdvisor(String what) {
			this.what = what;
		}

		@Override
		public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
			System.out.println(what);
			return callAdvisorChain.nextCall(chatClientRequest);
		}

		@Override
		public String getName() {
			return UUID.randomUUID().toString();
		}

		@Override
		public int getOrder() {
			return 0;
		}

	}

	@Test
	void foo() {
		ScriptedChatModel chatModel = new ScriptedChatModel().reply("hi");
		ChatClient chatClient = ChatClient.builder(chatModel).defaultAdvisors(new LoggingAdvisor("static")).build();

		System.out.println(chatClient.prompt("hello").advisors(new LoggingAdvisor("per-call")).call().content());
		chatModel.reply("hi2");
		System.out.println(chatClient.prompt("hello").call().content());




		ModelAccessor modelAccessor = new ModelAccessor() {
			@Override
			public ChatResponse call(Prompt prompt, ExecutionContext context) {
				return chatClient.prompt(prompt).call().chatResponse();
			}
		};

	}

	@Test
	void newAgent() {
		ScriptedChatModel chatModel = new ScriptedChatModel()
				.replyWithToolCall("search", "\"something\"")
				.replyWithToolCall("search", "\"more\"")
				.reply("hi")
				;

		ToolCallback search = FunctionToolCallback.builder("search", (String query) -> "you asked for " + query)
				.description("Search documents")
				.inputType(String.class)
				.build();


		ChatClientAgent2 agent = ChatClientAgent2.builder(chatModel)
				.listener(AgentListener.of(AgentEvent.class, System.out::println))
				.toolCallbacks(search)
				.build();

		var result = agent.result("hello").output();

		System.out.println(result);

		chatModel.lastPrompt().getInstructions().forEach(System.out::println);
	}

}

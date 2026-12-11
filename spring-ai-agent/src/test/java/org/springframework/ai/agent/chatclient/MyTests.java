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

import org.junit.jupiter.api.Test;

import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;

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
	}

}

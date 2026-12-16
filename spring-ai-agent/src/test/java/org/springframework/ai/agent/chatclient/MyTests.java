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

import org.junit.jupiter.api.Test;

import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentListener;
import org.springframework.ai.agent.chatclient2.ChatClientAgent2;
import org.springframework.ai.agent.test.ScriptedChatModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;

public class MyTests {

	@Test
	void newAgent() {
		ScriptedChatModel chatModel = new ScriptedChatModel().replyWithToolCall("search", "\"something\"")
			.replyWithToolCall("search", "\"more\"")
			.reply("hi");

		ToolCallback search = FunctionToolCallback.builder("search", (String query) -> "you asked for " + query)
			.description("Search documents")
			.inputType(String.class)
			.build();

		ChatClient chatClient = ChatClient.builder(chatModel).build();

		Agent<String, String> agent = ChatClientAgent2.builder(chatClient)
			.listener(AgentListener.of(AgentEvent.class, System.out::println))
			.toolCallbacks(search)
			.build();

		var result = agent.result("hello").output();

		System.out.println(result);

		chatModel.lastPrompt().getInstructions().forEach(System.out::println);
	}

}

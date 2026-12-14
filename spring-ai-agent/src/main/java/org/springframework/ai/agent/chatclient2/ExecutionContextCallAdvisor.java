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

import java.util.List;

import org.springframework.ai.agent.ExecutionContext;
import org.springframework.ai.agent.ModelExecutionContext;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ChatModelCallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.core.Ordered;

/**
 * An alternative to {@link ChatModelCallAdvisor} that goes through
 * {@link ModelExecutionContext#call(Message)} to call a model.
 * <p>
 * This allows leveraging the {@link ExecutionContext#getPipeline()}.
 */
public class ExecutionContextCallAdvisor implements CallAdvisor {

	private final ModelExecutionContext modelExecutionContext;

	public ExecutionContextCallAdvisor(ModelExecutionContext modelExecutionContext) {
		this.modelExecutionContext = modelExecutionContext;
	}

	@Override
	public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
		Message topOfConversation = null;
		List<Message> messages = this.modelExecutionContext.getConversation().getMessages();
		if (!messages.isEmpty()) {
			topOfConversation = messages.get(messages.size() - 1);
		}
		List<Message> msgsFromRequest = chatClientRequest.prompt().getInstructions();
		int index = msgsFromRequest.lastIndexOf(topOfConversation);
		this.modelExecutionContext.getConversation()
			.appendMessages(this.modelExecutionContext, msgsFromRequest.subList(index + 1, msgsFromRequest.size()));

		// Does NOT call the rest of the advisor chain!
		AssistantMessage assistantMessage = this.modelExecutionContext.call();
		return ChatClientResponse.builder()
			.chatResponse(ChatResponse.builder().generations(List.of(new Generation(assistantMessage))).build())
			.build();
	}

	@Override
	public String getName() {
		return "call";
	}

	@Override
	public int getOrder() {
		return Ordered.LOWEST_PRECEDENCE - 1;
	}

}

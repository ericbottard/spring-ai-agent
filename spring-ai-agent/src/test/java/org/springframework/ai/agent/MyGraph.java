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

package org.springframework.ai.agent;

import org.springframework.ai.agent.serialization.SerializableStorage.Key;

public class MyGraph {

	public static final Key<String> WHAT = Key.of("what", String.class);

	public Integer add(Integer in, ExecutionContext ctx) {
		return in + 2;
	}

	public String repeat(Integer howMany, ExecutionContext ctx) {
		return ctx.getStorage().get(WHAT).repeat(howMany);
	}

	public Integer store(Input input, ExecutionContext ctx) {
		ctx.getStorage().set(WHAT, input.text);
		return input.n;
	}

	public record Input(int n, String text) {
	}

}

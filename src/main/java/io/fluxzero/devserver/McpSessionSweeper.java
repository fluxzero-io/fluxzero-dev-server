/*
 * Copyright (c) Fluxzero IP B.V. or its affiliates. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.fluxzero.devserver;

import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import reactor.core.Scannable;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

/**
 * MCP 2.1 and 2.2 cancel the servlet's idle-session sweep but leave its dedicated scheduler running.
 * Remove this adapter once the SDK closes it (https://github.com/modelcontextprotocol/java-sdk/issues/1342).
 */
final class McpSessionSweeper implements AutoCloseable {
    private static final String NAME = "single(\"streamable-http-server-transport-session-sweeper\")";
    private Scheduler scheduler;

    HttpServletStreamableServerTransportProvider build(HttpServletStreamableServerTransportProvider.Builder builder) {
        // Reactor registers decorators globally. Observe only this synchronous build, even during concurrent starts.
        Thread owner = Thread.currentThread();
        String key = "fluxzero-dev-mcp-" + UUID.randomUUID();
        Schedulers.addExecutorServiceDecorator(key, (candidate, executor) -> {
            if (Thread.currentThread() == owner && NAME.equals(Scannable.from(candidate).scan(Scannable.Attr.NAME))) {
                scheduler = candidate;
            }
            return executor;
        });
        try {
            return builder.build();
        } finally {
            Schedulers.removeExecutorServiceDecorator(key);
        }
    }

    @Override
    public void close() {
        if (scheduler != null) {
            scheduler.dispose();
        }
    }
}

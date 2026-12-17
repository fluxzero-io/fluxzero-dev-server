/*
 * Copyright (c) Fluxzero IP B.V. or its affiliates. All Rights Reserved.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and limitations under the License.
 */
package io.fluxzero.devserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.fluxzero.tools.account.AccountConfiguration;
import io.fluxzero.tools.account.LocalAccountService;
import io.fluxzero.tools.account.SecureCredentialStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DevAccountTest {
    @Test void constructionAndShutdownDoNotInitializeOptionalAccountFeatures() {
        var calls = new AtomicInteger();
        try (var account = new DevAccount(() -> { calls.incrementAndGet(); throw new IllegalStateException("private-detail"); })) {
            assertEquals(0, calls.get());
        }
        assertEquals(0, calls.get());
    }

    @Test void accountInitializationFailuresAreCustomerSafeAndContained() throws Exception {
        try (var account = new DevAccount(() -> { throw new IllegalStateException("private-detail"); })) {
            String result = new ObjectMapper().writeValueAsString(account.call("status"));
            assertTrue(result.contains("You can keep working locally"));
            assertFalse(result.contains("private-detail"));
        }
    }

    @Test void devboardAndAgentShareRetryDeadlineAndOnlyRetryAfterUserAction(@TempDir Path directory) throws Exception {
        var requests = new java.util.concurrent.atomic.AtomicInteger();
        var issuer = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        issuer.createContext("/.well-known/openid-configuration", exchange -> {
            requests.incrementAndGet();
            exchange.getResponseHeaders().set("Retry-After", "3");
            exchange.sendResponseHeaders(429, -1);
            exchange.close();
        });
        issuer.start();
        URI origin = URI.create("http://127.0.0.1:" + issuer.getAddress().getPort());
        var config = new AccountConfiguration("test", origin, "native", "", origin, directory, false, Duration.ofSeconds(10));
        var mapper = new ObjectMapper();
        try (var account = new DevAccount(() -> new LocalAccountService(config, SecureCredentialStore.system(), uri -> fail("No browser expected")))) {
            var tools = AccountTools.tools(account, mapper);
            var login = tools.stream().filter(tool -> tool.tool().name().equals("start_login")).findFirst().orElseThrow();
            var call = new io.modelcontextprotocol.spec.McpSchema.CallToolRequest("start_login", Map.of());
            account.call("login");
            long timeout = System.nanoTime() + Duration.ofSeconds(5).toNanos();
            var status = mapper.valueToTree(account.call("status")).path("account");
            while (status.path("state").asText().equals("signing_in") && System.nanoTime() < timeout) {
                Thread.sleep(10);
                status = mapper.valueToTree(account.call("status")).path("account");
            }
            assertEquals("rate_limited", status.path("issue").asText());
            long retryAt = status.path("retryAt").asLong();
            var early = login.callHandler().apply(null, call);
            assertTrue(early.isError());
            var error = mapper.valueToTree(early.structuredContent()).path("error");
            assertEquals("rate_limited", error.path("code").asText());
            assertEquals(retryAt, error.path("retryAt").asLong());
            assertEquals(1, requests.get());
            Thread.sleep(Math.max(0, retryAt - System.currentTimeMillis()));
            assertEquals(1, requests.get());
            login.callHandler().apply(null, call);
            long end = System.nanoTime() + Duration.ofSeconds(5).toNanos();
            while (requests.get() == 1 && System.nanoTime() < end) Thread.sleep(10);
            assertEquals(2, requests.get());
        } finally { issuer.stop(0); }
    }

    @Test void accountStatusWorksWithoutProjectProcessesNetworkOrCredentialAccess(@TempDir Path directory) throws Exception {
        var configuration = new AccountConfiguration("test", URI.create("https://unreachable.example.test"), "test-client", "",
                URI.create("https://unreachable.example.test/account"), directory.resolve("account"), false, Duration.ofSeconds(10));
        var store = new SecureCredentialStore() {
            public Optional<byte[]> read(String key, boolean interactive) { throw new AssertionError("No credential access"); }
            public void write(String key, byte[] value, boolean interactive) { throw new AssertionError("No credential write"); }
            public void delete(String key, boolean interactive) { throw new AssertionError("No credential delete"); }
        };
        try (var account = new DevAccount(() -> new LocalAccountService(configuration, store, uri -> fail("No browser")))) {
            assertTrue(new ObjectMapper().writeValueAsString(account.call("status")).contains("signed_out"));
            var tools = AccountTools.tools(account, new ObjectMapper());
            assertEquals(java.util.Set.of("get_account", "start_login", "logout"), tools.stream().map(t -> t.tool().name()).collect(java.util.stream.Collectors.toSet()));
            assertTrue(tools.getFirst().tool().annotations().readOnlyHint());
            assertFalse(Files.exists(configuration.directory()));
            assertFalse(tools.stream().filter(t -> t.tool().name().equals("start_login")).findFirst().orElseThrow().tool().annotations().idempotentHint());
        }
    }
}

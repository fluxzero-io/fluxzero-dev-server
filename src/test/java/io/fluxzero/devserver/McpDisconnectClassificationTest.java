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

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.classic.spi.LoggingEventVO;
import ch.qos.logback.core.spi.FilterReply;
import io.modelcontextprotocol.spec.McpTransportException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.SocketTimeoutException;

import static ch.qos.logback.core.spi.FilterReply.DENY;
import static ch.qos.logback.core.spi.FilterReply.NEUTRAL;
import static io.fluxzero.devserver.McpLogAdapter.Kind.CLIENT_DISCONNECT;
import static io.fluxzero.devserver.McpLogAdapter.Kind.NOT_MCP;
import static io.fluxzero.devserver.McpLogAdapter.Kind.OTHER_MCP;
import static io.fluxzero.devserver.McpLogAdapter.classify;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class McpDisconnectClassificationTest {
    private static final Logger MCP = (Logger) LoggerFactory.getLogger("io.modelcontextprotocol.server.McpAsyncServer");
    private static final String SEND = "Failed to send message to session abc";
    private static final String NOTIFY = "Failed to notify session abc of resource update for fluxzero://example";

    @ParameterizedTest
    @ValueSource(strings = {"Client disconnected", "Stream closed", "Stream is not available", "Stream not available"})
    void recognizesClosuresDuringSendKeepAliveAndResourceNotification(String reason) {
        assertEquals(CLIENT_DISCONNECT, classify(event(SEND + ": " + reason)));
        assertEquals(CLIENT_DISCONNECT, classify(event("Failed to send keep-alive ping to session abc: " + reason)));
        assertEquals(CLIENT_DISCONNECT, classify(notification(new IOException(reason))));
    }

    @Test
    void leavesUnrelatedFailuresVisibleEvenWhenTheyMentionAClosedStream() {
        var closed = new IOException("Client disconnected");
        assertEquals(OTHER_MCP, classify(event("Failed to initialize transport: Client disconnected")));
        assertEquals(OTHER_MCP, classify(event(NOTIFY, closed)));
        assertEquals(OTHER_MCP, classify(event(NOTIFY, new McpTransportException("Initialization", closed))));
        assertEquals(OTHER_MCP, classify(notification(new IllegalStateException("Client disconnected"))));
        assertEquals(OTHER_MCP, classify(notification(new IOException())));
        assertEquals(OTHER_MCP, classify(event(null)));
    }

    @Test
    void recognizesTheSameClosureInASerializedLogEvent() {
        var event = notification(new IOException("Client disconnected"));
        assertEquals(CLIENT_DISCONNECT, classify(LoggingEventVO.build(event)));
    }

    @Test
    void keepsTimeoutsAndUnknownProtocolErrorsVisible() {
        assertEquals(OTHER_MCP, classify(notification(new SocketTimeoutException("Stream closed"))));
        assertEquals(OTHER_MCP, classify(event(SEND + ": invalid protocol: Client disconnected")));
    }

    @Test
    void leavesOtherLoggersAlone() {
        var other = event(SEND + ": Client disconnected");
        other.setLoggerName("customer.Handler");
        assertEquals(NOT_MCP, classify(other));
        assertEquals(NEUTRAL, consoleDecision(other));
    }

    @Test
    void configuredConsoleOmitsExpectedClosureButKeepsProtocolFailures() {
        assertEquals(DENY, consoleDecision(event(SEND + ": Client disconnected")));
        assertEquals(DENY, consoleDecision(notification(new IOException("Client disconnected"))));
        assertEquals(NEUTRAL, consoleDecision(event(SEND + ": invalid protocol")));
        assertEquals(NEUTRAL, consoleDecision(notification(new IOException("invalid protocol"))));
    }

    private static FilterReply consoleDecision(LoggingEvent event) {
        var root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        var console = root.getAppender("STDOUT");
        assertNotNull(console);
        return console.getFilterChainDecision(event);
    }

    private static LoggingEvent notification(Exception cause) {
        return event(NOTIFY, new McpTransportException(SEND, cause));
    }

    private static LoggingEvent event(String message) {
        return event(message, null);
    }

    private static LoggingEvent event(String message, Throwable failure) {
        return new LoggingEvent(null, MCP, Level.ERROR, message, failure, null);
    }
}

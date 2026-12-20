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

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import io.modelcontextprotocol.spec.McpTransportException;

import java.io.IOException;

/**
 * Isolates the MCP Java SDK 2.x log formats until it exposes a distinct stream failure signal.
 * See <a href="https://github.com/modelcontextprotocol/java-sdk/issues/1374">java-sdk #1374</a>.
 */
final class McpLogAdapter {
    enum Kind { NOT_MCP, CLIENT_DISCONNECT, OTHER_MCP }

    private McpLogAdapter() {
    }

    static Kind classify(ILoggingEvent event) {
        String logger = event.getLoggerName();
        if (logger == null || !logger.startsWith("io.modelcontextprotocol.")) {
            return Kind.NOT_MCP;
        }
        return clientDisconnected(event) ? Kind.CLIENT_DISCONNECT : Kind.OTHER_MCP;
    }

    private static boolean clientDisconnected(ILoggingEvent event) {
        String message = event.getFormattedMessage();
        if (message == null) return false;
        if (sessionSendFailed(message)) {
            int separator = message.indexOf(": ");
            return separator >= 0 && closedStream(message.substring(separator + 2));
        }

        // MCP 2.2 can report the same send failure again through a resource notification.
        return message.startsWith("Failed to notify session ") && closedDuringSend(event.getThrowableProxy());
    }

    private static boolean closedDuringSend(IThrowableProxy failure) {
        if (!isType(failure, McpTransportException.class) || !sessionSendFailed(failure.getMessage())) {
            return false;
        }
        var cause = failure.getCause();
        return isType(cause, IOException.class) && closedStream(cause.getMessage());
    }

    // Logback also supplies serialized events. Only a plain IOException matches the SDK's closed writer.
    private static boolean isType(IThrowableProxy error, Class<? extends Throwable> type) {
        return error != null && type.getName().equals(error.getClassName());
    }

    private static boolean sessionSendFailed(String message) {
        return message != null && (message.startsWith("Failed to send message to session ")
                || message.startsWith("Failed to send keep-alive ping to session "));
    }

    private static boolean closedStream(String reason) {
        return switch (reason) {
            case "Client disconnected", "Stream closed", "Stream is not available", "Stream not available" -> true;
            case null, default -> false;
        };
    }
}

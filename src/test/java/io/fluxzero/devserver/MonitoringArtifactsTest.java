/*
 * Copyright (c) Fluxzero IP B.V. or its affiliates. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.fluxzero.devserver;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class MonitoringArtifactsTest {
    @TempDir Path cache;
    private final Map<String, String> files = Map.of("auditlog.jar", "backend", "ui/index.html", "dashboard");

    @Test void extractsWithoutCheckoutReusesCacheAndRepairsCorruption() throws Exception {
        byte[] zip = zip(files);
        var manifest = manifest(zip, files);
        AtomicInteger reads = new AtomicInteger();
        MonitoringArtifacts.ArchiveSource source = () -> {
            reads.incrementAndGet();
            return new ByteArrayInputStream(zip);
        };
        var artifacts = MonitoringArtifacts.extract(cache, manifest, source);
        assertEquals("backend", Files.readString(artifacts.jar()));
        assertEquals("dashboard", Files.readString(artifacts.ui().resolve("index.html")));
        assertEquals(artifacts, MonitoringArtifacts.extract(cache, manifest, source));
        assertEquals(1, reads.get());
        Files.writeString(artifacts.jar(), "corrupt");
        MonitoringArtifacts.extract(cache, manifest, source);
        assertEquals(2, reads.get());
        assertEquals("backend", Files.readString(artifacts.jar()));
    }

    @Test void refusesIncorrectArchiveChecksumAndCleansStaging() throws Exception {
        byte[] zip = zip(files);
        assertThrows(IOException.class, () -> MonitoringArtifacts.extract(cache, manifest(zip, files),
                () -> new ByteArrayInputStream(new byte[]{1, 2, 3})));
        try (var remaining = Files.list(cache)) {
            assertTrue(remaining.allMatch(path -> path.toString().endsWith(".lock")));
        }
    }

    @Test void refusesMissingFilesAndIncorrectFileChecksums() throws Exception {
        for (var contents : java.util.List.of(Map.of("auditlog.jar", "backend"),
                Map.of("auditlog.jar", "altered", "ui/index.html", "dashboard"))) {
            byte[] zip = zip(contents);
            assertThrows(IOException.class, () -> MonitoringArtifacts.extract(cache, manifest(zip, files),
                    () -> new ByteArrayInputStream(zip)));
        }
    }

    @Test void refusesTraversalEvenInAnOtherwiseChecksummedArchive() throws Exception {
        byte[] zip = zip(Map.of("../escaped", "escape", "auditlog.jar", "backend", "ui/index.html", "dashboard"));
        assertThrows(IOException.class, () -> MonitoringArtifacts.extract(cache, manifest(zip, files),
                () -> new ByteArrayInputStream(zip)));
        assertFalse(Files.exists(cache.resolve("escaped")));
    }

    @Test void optOutAndExplicitOverridesNeverResolveTheBundle() {
        var disabled = new DevMonitoringConfig(null, null, null, null, null, null, null, null, null, false);
        assertSame(disabled, disabled.withResolvedArtifacts());
        var custom = new DevMonitoringConfig("a.jar", "ui", null, null, null, null, null, null, null);
        assertSame(custom, custom.withResolvedArtifacts());
    }

    @Test void downloadsThePinnedVersionOnceAndReusesItOffline() throws Exception {
        String previousCache = System.getProperty(MonitoringArtifacts.CACHE_PROPERTY);
        String previousRepository = System.getProperty(MonitoringArtifacts.REPOSITORY_PROPERTY);
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            var directory = Path.of("target/monitoring");
            var manifest = new ObjectMapper().readValue(
                    getClass().getResource("/dev-monitoring/manifest.json"), MonitoringArtifacts.Manifest.class);
            String name = "fluxzero-dev-monitoring-" + manifest.version() + ".jar";
            var bundle = directory.resolve(name);
            var requests = new AtomicInteger();
            server.createContext("/io/fluxzero/fluxzero-dev-monitoring/" + manifest.version() + "/" + name, exchange -> {
                try (exchange) {
                    if (requests.incrementAndGet() == 1) {
                        exchange.sendResponseHeaders(503, -1);
                        return;
                    }
                    exchange.sendResponseHeaders(200, Files.size(bundle));
                    Files.copy(bundle, exchange.getResponseBody());
                }
            });
            server.start();
            System.setProperty(MonitoringArtifacts.CACHE_PROPERTY, cache.toString());
            System.setProperty(MonitoringArtifacts.REPOSITORY_PROPERTY, "http://127.0.0.1:" + server.getAddress().getPort());
            var failure = assertThrows(DevServerStartupException.class, MonitoringArtifacts::resolve);
            assertTrue(failure.getMessage().contains("HTTP 503"));
            var config = DevMonitoringConfig.defaults().withResolvedArtifacts();
            assertTrue(Files.size(Path.of(config.auditlogJar())) > 1_000_000);
            assertTrue(Files.readString(Path.of(config.uiDirectory(), "index.html")).contains("<html"));
            assertEquals(2, requests.get());
            server.stop(0);
            assertEquals(config, DevMonitoringConfig.defaults().withResolvedArtifacts());
        } finally {
            server.stop(0);
            restore(MonitoringArtifacts.CACHE_PROPERTY, previousCache);
            restore(MonitoringArtifacts.REPOSITORY_PROPERTY, previousRepository);
        }
    }

    private static void restore(String key, String previous) {
        if (previous == null) System.clearProperty(key);
        else System.setProperty(key, previous);
    }

    private static MonitoringArtifacts.Manifest manifest(byte[] zip, Map<String, String> expected) throws Exception {
        var checksums = new java.util.HashMap<String, String>();
        for (var file : expected.entrySet()) checksums.put(file.getKey(), sha(file.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        return new MonitoringArtifacts.Manifest("1.0.0", sha(zip), checksums);
    }

    private static String sha(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static byte[] zip(Map<String, String> files) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            for (var file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}

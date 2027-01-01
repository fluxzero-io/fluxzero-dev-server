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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;

@EnabledOnOs({OS.LINUX, OS.MAC})
class TestGatedActivationTest {
    @Test
    void optOutPreservesActivationBeforeRedTests(@TempDir Path project) throws Exception {
        fixture(project);
        Files.writeString(project.resolve(".fluxzero/dev.yaml"), "testsBeforeActivation: false\n", StandardOpenOption.APPEND);
        System.setProperty(FluxzeroSdkVersionDetector.VERSION_OVERRIDE_PROPERTY, DevServerVersion.sdkVersion());
        var config = DevServerConfig.fromArgs(new String[]{"--project-dir", project.toString(), "--no-watch",
                "--no-compile-on-start", "--idp", "external", "--main-class", "Example"});
        try (var server = new DevServer(config).start(); var ready = Executors.newSingleThreadScheduledExecutor()) {
            Map<?, ?> pending = (Map<?, ?>) field(server, "appReadiness");
            ready.scheduleWithFixedDelay(() -> pending.values().forEach(p -> {
                try {
                    var method = p.getClass().getDeclaredMethod("ready"); method.setAccessible(true);
                    ((CompletableFuture<?>) method.invoke(p)).complete(null);
                } catch (Exception e) { throw new AssertionError(e); }
            }), 0, 20, TimeUnit.MILLISECONDS);
            Object runtime = ((Map<?, ?>) field(server, "projects")).values().iterator().next();
            var pipeline = (CompilePipeline) field(runtime, "compilePipeline");
            server.requestCompile(Set.of(project.resolve("pom.xml")));
            await(() -> pipeline.activeSnapshot() != null);
            assertEquals(1, pipeline.activeSnapshot().buildNumber());
            await(() -> Files.exists(project.resolve("test-started")));
            Files.writeString(project.resolve("fail-test"), "");
            Files.writeString(project.resolve("release-test"), "");
            await(() -> Files.exists(project.resolve("test-finished")));
            assertEquals(1, pipeline.activeSnapshot().buildNumber(), "red version already active");
            ready.shutdownNow();
        } finally { System.clearProperty(FluxzeroSdkVersionDetector.VERSION_OVERRIDE_PROPERTY); }
    }

    @Test
    void redThenTestOnlyRepairPreservesActiveVersionAndRuntime(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            assertNull(h.pipeline.activeSnapshot(), "first start must wait for tests");
            h.release(false);
            await(() -> h.active() == 1);
            long runtimePid = h.server.session().runtime().pid();
            long appPid = h.server.session().app().pid();
            h.resetRun();
            Files.writeString(project.resolve("src/main/java/Example.java"),
                    "public class Example { public static void main(String[] args) throws Exception { Thread.sleep(120000); } }");
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            assertEquals(1, h.active());
            h.release(true);
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals(1, h.active());
            assertTrue(ProcessUtils.isAlive(appPid));
            h.resetRun();
            Path test = project.resolve("src/test/java/ExampleTest.java");
            Files.createDirectories(test.getParent()); Files.writeString(test, "// repaired test");
            h.server.requestCompile(Set.of(test));
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> h.active() == 3);
            assertEquals(runtimePid, h.server.session().runtime().pid());
            assertFalse(ProcessUtils.isAlive(appPid));
        }
    }

    @Test
    void staleGreenResultDoesNotReleaseChangedSourcesBeforeDebounce(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            Files.writeString(project.resolve("src/main/java/Example.java"), "// changed during tests", StandardOpenOption.APPEND);
            h.release(false);
            await(() -> h.server.session().reload().detail() != null && h.server.session().reload().detail().contains("test result cannot activate"));
            assertEquals(0, h.active());
            h.resetRun(); h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> h.active() == 2);
        }
    }

    @Test
    void pausedCandidateCanBeApprovedByManualRun(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.tests.setAutomaticPaused(true);
            h.compile();
            await(() -> h.server.session().reload().detail() != null && h.server.session().reload().detail().contains("waiting for candidate tests"));
            assertFalse(Files.exists(project.resolve("test-started")));
            assertEquals(0, h.active());
            h.tests.requestFullRun();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> h.active() == 1);
        }
    }

    @Test
    void disabledTestsBlockFirstStart(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project, "--no-tests")) {
            h.compile();
            await(() -> h.server.session().reload().detail() != null
                    && h.server.session().reload().detail().contains("tests disabled"));
            assertEquals(0, h.active());
            assertFalse(Files.exists(project.resolve("test-started")));
        }
    }

    @Test
    void processErrorAndMissingTestsBlockAndManualRetryRecovers(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            Files.writeString(project.resolve("test-error"), "");
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals(0, h.active());
            Files.delete(project.resolve("test-error"));
            Files.writeString(project.resolve("no-tests"), "");
            h.tests.requestFullRun();
            await(() -> h.server.session().reload().detail().contains("no passing tests"));
            assertEquals(0, h.active());
            Files.delete(project.resolve("no-tests"));
            h.tests.requestFullRun();
            await(() -> h.active() == 1);
        }
    }

    @Test
    void zeroExitWithRedReportCannotActivate(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            Files.writeString(project.resolve("ignore-failure"), "");
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(true);
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals(0, h.active());
        }
    }

    @Test
    void changesDuringReadinessDoNotReplaceLastReadyVersion(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.compile(); h.release(false);
            await(() -> h.active() == 1);
            h.signalReady.set(false);
            h.resetRun(); h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> !h.pending.isEmpty());
            Files.writeString(project.resolve("src/main/java/Example.java"), "// newer candidate", StandardOpenOption.APPEND);
            h.compile();
            h.signalReady.set(true);
            await(() -> h.active() >= 3);
            assertNotEquals(2, h.active());
        }
    }

    @Test
    void newerCompileInterruptsTestsAndRejectsAnOlderGreenResult(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            Files.writeString(project.resolve("src/main/java/Example.java"), "// newer", StandardOpenOption.APPEND);
            h.compile();
            await(() -> h.runCount() >= 2);
            assertEquals(0, h.active());
            h.release(false);
            await(() -> h.active() == 2);
        }
    }

    @Test
    void successfulTestsWithChangedBuildOutputsDoNotApproveCandidate(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            Files.writeString(project.resolve("mutate-output"), "");
            h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(false);
            await(() -> h.server.session().reload().detail() != null
                    && h.server.session().reload().detail().contains("application outputs changed"));
            assertEquals(0, h.active());
        }
    }

    @Test
    void failedStartupKeepsOldVersionAndNextSaveRecovers(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            h.compile(); h.release(false);
            await(() -> h.active() == 1);
            h.signalReady.set(false);
            Files.writeString(project.resolve("src/main/java/Example.java"),
                    "public class Example { public static void main(String[] args) { System.exit(1); } }");
            h.compile();
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals(1, h.active());
            Files.writeString(project.resolve("src/main/java/Example.java"),
                    "public class Example { public static void main(String[] args) throws Exception { Thread.sleep(120000); } }");
            h.signalReady.set(true); h.compile();
            await(() -> h.active() == 3);
        }
    }

    @Test
    void resourceOnlyCandidateKeepsPreviousImmutableResourcesUntilGreen(@TempDir Path project) throws Exception {
        fixture(project);
        Path resource = project.resolve("src/main/resources/version.txt");
        Files.createDirectories(resource.getParent()); Files.writeString(resource, "v1");
        try (var h = new Harness(project)) {
            h.compile(); h.release(false);
            await(() -> h.active() == 1);
            h.resetRun(); Files.writeString(resource, "v2");
            h.server.requestCompile(Set.of(resource));
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(true);
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals("v1", Files.readString(h.pipeline.activeSnapshot().classesDirectory().resolve("version.txt")));
            Files.delete(project.resolve("fail-test"));
            h.tests.requestFullRun();
            await(() -> h.active() == 2);
            assertEquals("v2", Files.readString(h.pipeline.activeSnapshot().classesDirectory().resolve("version.txt")));
        }
    }

    @Test
    void oneProjectGateProtectsAllSelectedApplicationInstances(@TempDir Path project) throws Exception {
        fixture(project);
        Files.writeString(project.resolve(".fluxzero/dev.yaml"), """
                apps: [first, second]
                applicationConfig:
                  first:
                    application: Example
                    applicationName: first
                  second:
                    application: Example
                    applicationName: second
                """, StandardOpenOption.APPEND);
        try (var h = new Harness(project)) {
            h.compile(); h.release(false);
            await(() -> h.active() == 1);
            Map<?, ?> apps = (Map<?, ?>) field(h.server, "currentApps");
            Map<?, ?> original = Map.copyOf(apps);
            assertEquals(2, original.size());
            h.resetRun(); h.compile();
            await(() -> Files.exists(project.resolve("test-started")));
            h.release(true);
            await(() -> "failed".equals(h.server.session().reload().state()));
            assertEquals(original, apps);
            Files.delete(project.resolve("fail-test")); h.tests.requestFullRun();
            await(() -> h.active() == 2);
            assertEquals(2, apps.size());
            assertTrue(original.values().stream().noneMatch(apps::containsValue));
        }
    }

    @Test
    void combinedSourceAndSeedChangeDefersCommandsUntilActivation(@TempDir Path project) throws Exception {
        fixture(project);
        try (var h = new Harness(project)) {
            var commands = field(h.server, "commandPipeline");
            var executor = (java.util.concurrent.ExecutorService) field(commands, "executor");
            var blocked = new java.util.concurrent.CountDownLatch(1);
            executor.submit(() -> {
                try { blocked.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            });
            // Hold the command worker so the scheduling decision is observable independently of dispatch.
            var requested = (java.util.concurrent.atomic.AtomicBoolean) field(commands, "rerunRequested");
            Path seed = project.resolve(DevCommandPipeline.COMMAND_DIRECTORY).resolve("seed.json");
            Files.createDirectories(seed.getParent());
            Files.writeString(seed, "{\"type\":\"example.Seed\",\"payload\":{}}");
            h.server.requestCompile(Set.of(project.resolve("pom.xml"), seed));
            await(() -> Files.exists(project.resolve("test-started")));
            Object runtime = ((Map<?, ?>) field(h.server, "projects")).values().iterator().next();
            var compiling = (java.util.concurrent.atomic.AtomicBoolean) field(runtime, "compileRunning");
            await(() -> !compiling.get());
            assertFalse(requested.get(), "unapproved candidate must not schedule its seed commands");
            h.release(false);
            await(() -> h.active() == 1);
            await(requested::get);
            // Server shutdown interrupts the held command worker and cancels the queued dispatch.
        }
    }

    static class Harness implements AutoCloseable {
        final Path project;
        final DevServer server;
        final CompilePipeline pipeline;
        final TestPipeline tests;
        final java.util.concurrent.atomic.AtomicBoolean signalReady = new java.util.concurrent.atomic.AtomicBoolean(true);
        final Map<?, ?> pending;
        final ScheduledExecutorService ready = Executors.newSingleThreadScheduledExecutor();
        Harness(Path project, String... extra) throws Exception {
            this.project = project;
            System.setProperty(FluxzeroSdkVersionDetector.VERSION_OVERRIDE_PROPERTY, DevServerVersion.sdkVersion());
            var args = new ArrayList<>(List.of("--project-dir", project.toString(), "--no-watch",
                    "--no-compile-on-start", "--idp", "external", "--main-class", "Example"));
            args.addAll(List.of(extra));
            server = new DevServer(DevServerConfig.fromArgs(args.toArray(String[]::new))).start();
            Object runtime = ((Map<?, ?>) field(server, "projects")).values().iterator().next();
            pipeline = (CompilePipeline) field(runtime, "compilePipeline");
            tests = (TestPipeline) field(runtime, "testPipeline");
            pending = (Map<?, ?>) field(server, "appReadiness");
            ready.scheduleWithFixedDelay(() -> pending.values().stream().filter(ignored -> signalReady.get()).forEach(p -> {
                try {
                    var method = p.getClass().getDeclaredMethod("ready"); method.setAccessible(true);
                    ((CompletableFuture<?>) method.invoke(p)).complete(null);
                } catch (Exception e) { throw new AssertionError(e); }
            }), 0, 20, TimeUnit.MILLISECONDS);
        }
        long active() { return pipeline.activeSnapshot() == null ? 0 : pipeline.activeSnapshot().buildNumber(); }
        int runCount() {
            try { return Integer.parseInt(Files.readString(project.resolve("test-count")).strip()); }
            catch (Exception e) { return 0; }
        }
        void compile() { server.requestCompile(Set.of(project.resolve("pom.xml"))); }
        void release(boolean fail) throws Exception {
            if (fail) Files.writeString(project.resolve("fail-test"), "");
            else Files.deleteIfExists(project.resolve("fail-test"));
            Files.writeString(project.resolve("release-test"), "");
        }
        void resetRun() throws Exception {
            for (String file : List.of("release-test", "test-started", "test-finished", "fail-test")) Files.deleteIfExists(project.resolve(file));
        }
        public void close() {
            ready.shutdownNow(); server.close();
            System.clearProperty(FluxzeroSdkVersionDetector.VERSION_OVERRIDE_PROPERTY);
        }
    }

    static void fixture(Path project) throws Exception {
        Files.writeString(project.resolve("pom.xml"), "<project/>");
        Files.createDirectories(project.resolve(".fluxzero"));
        Files.writeString(project.resolve(".fluxzero/dev.yaml"), "version: 1\nmonitoring:\n  enabled: false\n");
        Path source = project.resolve("src/main/java/Example.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "public class Example { public static void main(String[] args) throws Exception { System.out.println(\"version-one\"); Thread.sleep(120000); } }");
        Path wrapper = project.resolve("mvnw");
        Files.writeString(wrapper, """
                #!/bin/sh
                set -eu
                case " $* " in
                  *" test "*)
                    count=0
                    if [ -f test-count ]; then count=$(cat test-count); fi
                    echo $((count + 1)) > test-count
                    touch test-started
                    while [ ! -f release-test ]; do sleep 0.02; done
                    if [ -f mutate-output ]; then echo generated > target/classes/generated.txt; fi
                    if [ -f test-error ]; then exit 7; fi
                    if [ -f no-tests ]; then exit 0; fi
                    mkdir -p target/surefire-reports
                    if [ -f fail-test ]; then
                      echo '<testsuite tests="1" failures="1"><testcase classname="ExampleTest" name="check"><failure message="red"/></testcase></testsuite>' > target/surefire-reports/TEST-example.xml
                      touch test-finished
                      if [ -f ignore-failure ]; then exit 0; fi
                      exit 1
                    fi
                    echo '<testsuite tests="1" failures="0"><testcase classname="ExampleTest" name="check"/></testsuite>' > target/surefire-reports/TEST-example.xml
                    touch test-finished
                    exit 0;;
                esac
                mkdir -p target/classes target/fluxzero-dev
                "$JAVA_HOME/bin/javac" -d target/classes src/main/java/Example.java
                if [ -d src/main/resources ]; then cp -R src/main/resources/. target/classes/; fi
                for arg in "$@"; do
                  case "$arg" in -Dmdep.outputFile=*) file="${arg#-Dmdep.outputFile=}"; mkdir -p "$(dirname "$file")"; : > "$file";; esac
                done
                """);
        assertTrue(wrapper.toFile().setExecutable(true));
    }
    static Object field(Object owner, String name) throws Exception {
        var f = owner.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(owner);
    }
    static void await(BooleanSupplier condition) throws Exception {
        long until = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (!condition.getAsBoolean() && System.nanoTime() < until) Thread.sleep(25);
        assertTrue(condition.getAsBoolean());
    }
}

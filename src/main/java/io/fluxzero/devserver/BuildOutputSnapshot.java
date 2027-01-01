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

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fingerprints the actual application outputs used to create an immutable candidate. */
record BuildOutputSnapshot(List<Path> roots, Map<Path, String> files) {
    static BuildOutputSnapshot capture(List<ApplicationBuild> applications) throws Exception {
        List<Path> roots = new ArrayList<>();
        for (ApplicationBuild app : applications) {
            roots.addAll(app.classesDirectories());
            roots.addAll(app.runtimeClasspath());
        }
        roots = roots.stream().map(p -> p.toAbsolutePath().normalize()).distinct().toList();
        return new BuildOutputSnapshot(roots, fingerprint(roots));
    }

    boolean unchanged() {
        try {
            return files.equals(fingerprint(roots));
        } catch (Exception e) {
            return false;
        }
    }

    private static Map<Path, String> fingerprint(List<Path> roots) throws Exception {
        Map<Path, String> result = new LinkedHashMap<>();
        for (Path root : roots) {
            if (Files.isDirectory(root)) {
                result.put(root, "directory");
                try (var files = Files.walk(root)) {
                    for (Path path : files.filter(Files::isRegularFile).sorted().toList()) hash(path, result);
                }
            } else if (Files.isRegularFile(root)) {
                hash(root, result);
            } else {
                result.put(root, "missing");
            }
        }
        return Map.copyOf(result);
    }

    private static void hash(Path path, Map<Path, String> result) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (var input = Files.newInputStream(path)) {
            byte[] buffer = new byte[8192];
            for (int n; (n = input.read(buffer)) >= 0;) digest.update(buffer, 0, n);
        }
        result.put(path, HexFormat.of().formatHex(digest.digest()));
    }
}

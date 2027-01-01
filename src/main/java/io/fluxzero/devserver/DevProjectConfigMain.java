/*
 * Copyright (c) Fluxzero IP B.V. or its affiliates. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.fluxzero.devserver;

/** Prints the project configuration reference owned by this dev-server version. */
public final class DevProjectConfigMain {
    private static final String REFERENCE = """
            # .fluxzero/dev.yaml
            version: 1

            # For multiple complete development configurations, replace the legacy fields below with profiles.
            # Select one with `fz dev --profile worker` or configure defaultProfile.
            # defaultProfile: app
            # profiles:
            #   app:
            #     environment: local
            #     apps: [app]
            #   worker:
            #     environment: local
            #     apps: [worker-local]
            #     frontend:
            #       command: "npm run worker -- --port {frontendPort}"

            # Shared application defaults. All fields except version are optional.
            environment: local
            # mainClass: com.example.Application
            # applicationName: example
            # namespace: local
            # port: 4200 # public URL for the complete dev environment; dynamic when omitted
            # idp: managed # managed or external
            # testsBeforeActivation: true # require fresh passing tests before activating a backend candidate
            # fastCompiler: false
            # frontendOnly: false # true skips the local Test Server, proxy, IDP, applications, compilation and tests

            # Environment overrides for the managed Test Server (including its embedded proxy).
            # Changes require an explicit restart; the server never restarts it automatically.
            # runtime:
            #   env:
            #     FLUXZERO_LOG_RETENTION: P2D

            # Auditlog is downloaded on first use and enabled by default for local backend environments.
            # Set monitoring: {enabled: false} to disable it in this project/profile.
            # Optional machine defaults: ~/.fluxzero/dev/monitoring.yaml (see docs/local-monitoring.md).
            # monitoring:
            #   storage: victorialogs # native instance per dev server; alternatively testserver
            #   retention: P1D # testserver defaults to PT15M; VictoriaLogs requires at least P1D
            #   maxDiskBytes: 1073741824 # VictoriaLogs retention threshold, not a hard quota
            #   maxRecords: 5000 # testserver only
            #   maxBytes: 8388608 # testserver serialized bytes, not heap
            #   javaExecutable: /path/to/java25/bin/java # defaults to supervisor Java
            #   victoriaLogsBinary: /path/to/victoria-logs-prod # optional offline binary override

            # Additional public gateway paths routed unchanged to Fluxzero. /api is always included.
            # backendPaths:
            #   - /webhooks

            # Application/module selectors to start. Omit apps to start all discovered applications.
            apps:
              - app

            # Named application flavors may be selected from apps or with: fz dev --app worker-local
            applicationConfig:
              worker-local:
                application: worker
                applicationName: worker
                # namespace: local-workers
                env:
                  FEATURE_MODE: local
                secrets:
                  API_TOKEN: "op://Shared vault/Worker/local token"

            # To compose independent Maven or Gradle roots, replace apps/applicationConfig with projects.
            # Each project owns its compile, source watch, rolling app replacement, and test pipeline.
            # projects:
            #   application:
            #     directory: .
            #     apps: [app]
            #   auditlog:
            #     directory: ../fluxzero-auditlog/backend
            #     apps: [auditlog-local]
            #     applicationConfig:
            #       auditlog-local:
            #         application: auditlog
            #         namespace: fluxzero_mp_prod-logs

            # Support services start before applications and frontends, except publicIngress (started concurrently).
            # Omit command and container for an external service.
            # Managed services receive a graceful stop within gracefulShutdownTimeout before remaining processes
            # are forced. stopCommand, when configured, runs first and shares that same shutdown deadline.
            # Named ports may be fixed numbers or dynamic. Service values can be used in app env and frontend fields.
            # Optional public ingress: the service URL becomes the browser-facing application origin.
            # Devboard keeps a separate loopback origin; port configures that console when ingress is enabled.
            # publicIngress: edge
            # gateway:
            #   host: localhost          # Host reachable by the ingress; e.g. host.containers.internal for Podman
            #   bindAddress: 127.0.0.1    # Interface reachable through the chosen container network
            # {gateway.host}, {gateway.port}, {gateway.url} are reserved before service setup/start.
            # A managed service setupCommand runs before command, bounded by readiness.timeout.
            # services:
            #   cache:
            #     container:
            #       image: "registry.example/cache@sha256:<64-hex-digest>"
            #       runtime: docker     # Docker-compatible CLI, e.g. podman
            #       pull: always        # always/verify, if-missing, never
            #       ports: {http: 8080}
            #     ports: {http: dynamic}
            #     url: "http://127.0.0.1:{servicePort.http}"
            #   victoriaLogs:
            #     directory: local/victoria-logs
            #     command: docker compose up --remove-orphans
            #     stopCommand: docker compose down --remove-orphans
            #     ports:
            #       http: dynamic
            #     url: "http://127.0.0.1:{servicePort.http}"
            #     env:
            #       COMPOSE_PROJECT_NAME: "my-app-{session.id}"
            #     readiness:
            #       http: "{url}/health"
            #       timeout: 3m
            #   webhookListener:
            #     command: webhook-listener --forward-to http://localhost:4242/api/webhook
            #     readiness:
            #       log: 'Ready!'
            #       timeout: 30s
            #     output:
            #       redact: ['whsec_[A-Za-z0-9]+']
            #   sharedMail:
            #     url: http://127.0.0.1:8025
            #
            # Readiness chooses one of http, tcp (host:port), or log (Java regular expression).
            # With no explicit probe, url supplies HTTP readiness. Log readiness requires command and searches
            # each ANSI-free stdout/stderr line once during startup; afterwards only process exit is monitored.
            # It does not prove ongoing connectivity to a remote service. Timeout defaults to 2m.
            # output.redact patterns replace matches with [REDACTED] before terminal, logs, diagnostics or MCP.
            # Redaction strips ANSI and also applies to stopCommand output; readiness sees the original line.
            # Patterns are compiled before startup, are not placeholders, and cannot be blank or invalid.
            #
            # Use resolved service values in an application flavor:
            # applicationConfig:
            #   app-with-logs:
            #     application: app
            #     env:
            #       LOGS_URL: "{services.victoriaLogs.url}"

            # Use command for a managed frontend, url for an externally managed frontend, or omit frontend.
            # directory is the command working directory. {frontendPort} is its private allocated port.
            # The frontend remains publicly available through port, not frontendPort.
            # With frontendOnly: true, all public traffic (including /api) goes to this frontend. The frontend may
            # use its own development proxy for a remote backend; backendPaths and backend settings are then invalid.
            frontend:
              directory: frontend
              setupCommand: "npm install --prefer-offline --no-audit --no-fund"
              command: "npm run dev -- --host 127.0.0.1 --port {frontendPort}"
              # readinessPath: /healthz # defaults to /; redirects are never followed
              # url: "http://127.0.0.1:5173"

            # To serve several frontends through one public gateway, replace frontend with frontends.
            # path is the public URL mount; omit it on the root frontend. More specific paths use longest-prefix
            # routing for HTTP and WebSockets. directory remains the local command working directory.
            # frontends:
            #   application:
            #     directory: frontend
            #     command: "npm run dev -- --host 127.0.0.1 --port {frontendPort}"
            #   auditlog:
            #     path: /marketplace/logs/1
            #     directory: ../fluxzero-auditlog/frontend
            #     command: "npm run start-dashboard -- --host 127.0.0.1 --port {frontendPort}"
            #     readinessPath: /healthz

            # Stop forgotten environments after inactivity. Use disabled to keep one running indefinitely.
            lifecycle:
              idleTimeout: 24h

            # Startup commands run once per in-memory runtime, in declaration order, and retry after failure.
            # Entries may reference TestFixture JSON files or define a named command inline.
            # TestFixture @class aliases resolve through application types covered by @RegisterType.
            # Glob matches are inserted alphabetically at the pattern's position; ** matches recursively.
            # Every command runs as $system under $user by default. Configure these once per profile.
            # systemUser and a command's user may be an id or a complete JSON/YAML user object. User ids require
            # Fluxzero SDK 1.236.0+ with defaults 2026.08.04+ (or fluxzero.auth.useUserIdMetadata=true); use complete
            # objects for applications on compatibility defaults. Explicit metadata wins over defaults; user wins
            # over metadata at userMetadataKey when both are configured on the same command.
            # commandDefaults:
            #   userMetadataKey: $user
            #   systemUser: $system
            # commands:
            #   - src/test/resources/users/*.json
            #   # Add user and/or metadata to one referenced file or glob using its path as the key.
            #   - src/test/resources/items/create-product.json:
            #       user: admin
            #       metadata:
            #         tenant: local
            #         # A custom provider key can also be supplied directly instead of user.
            #         $sender: admin
            #   - create-extra-admin:
            #       user:
            #         name: Legacy Admin
            #       type: com.example.CreateUser
            #       revision: 0
            #       payload:
            #         name: Local Admin
            #       metadata:
            #         source: dev
            """;

    private DevProjectConfigMain() {
    }

    public static void main(String[] args) {
        if (args.length > 0) {
            throw new IllegalArgumentException("fz dev config does not accept arguments");
        }
        System.out.print(REFERENCE);
    }

    static String reference() {
        return REFERENCE;
    }
}

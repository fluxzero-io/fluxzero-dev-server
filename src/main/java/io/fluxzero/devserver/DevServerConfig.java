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

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration for the local Fluxzero dev server.
 *
 * @param projectDirectory        Maven or Gradle project directory
 * @param mainClass               optional application main class override; auto-detected when omitted
 * @param applicationName         Fluxzero application/client name for the app process
 * @param namespace               optional Fluxzero namespace/project id
 * @param watch                   whether source watching is enabled
 * @param compileOnStart          whether to compile and launch the app on startup
 * @param testsEnabled            whether background tests are enabled
 * @param startupTimeout          timeout for app readiness
 * @param gracefulShutdownTimeout timeout for application and managed support-service shutdown
 * @param debounce                debounce duration for source/test changes
 * @param frontend                optional frontend adapter configuration
 * @param appArgs                 application arguments
 * @param fastCompilerEnabled     whether ordinary Java source changes may use the Maven-correct fast compiler
 * @param environment             Fluxzero application environment, for example {@code local} or {@code dev}
 * @param applications            optional reactor applications/modules to start; all discovered apps start when empty
 * @param gatewayPort             public frontend/backend gateway port; {@code 0} allocates a free dynamic port
 * @param idpMode                 managed local IDP or application-owned external IDP
 * @param applicationConfig       named per-application launch configurations loaded from project config
 * @param idleTimeout             inactivity timeout for the environment; zero disables it
 * @param profile                 selected named development profile, or {@code null} for legacy configuration
 * @param frontends               routed frontend configurations, including the root frontend
 * @param projects                independently built projects sharing this environment
 * @param services                managed or external support services shared by the environment
 * @param ingress                 optional managed public ingress and internal gateway binding
 * @param backendEnabled          whether the local Fluxzero Test Server, proxy and applications are started
 */
public record DevServerConfig(
        Path projectDirectory,
        String mainClass,
        String applicationName,
        String namespace,
        boolean watch,
        boolean compileOnStart,
        boolean testsEnabled,
        Duration startupTimeout,
        Duration gracefulShutdownTimeout,
        Duration debounce,
        FrontendConfig frontend,
        List<String> appArgs,
        boolean fastCompilerEnabled,
        String environment,
        List<String> applications,
        int gatewayPort,
        IdpMode idpMode,
        Map<String, DevApplicationConfig> applicationConfig,
        Duration idleTimeout,
        String profile,
        List<RoutedFrontend> frontends,
        List<DevBuildProject> projects,
        Map<String, DevServiceConfig> services,
        boolean backendEnabled,
        DevIngressConfig ingress,
        DevRuntimeConfig runtime
) {
    public static final Duration DEFAULT_STARTUP_TIMEOUT = Duration.ofSeconds(20);
    public static final Duration DEFAULT_GRACEFUL_SHUTDOWN_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration DEFAULT_DEBOUNCE = Duration.ofMillis(300);
    public static final Duration DEFAULT_IDLE_TIMEOUT = Duration.ofHours(24);

    public DevServerConfig {
        runtime = runtime == null ? new DevRuntimeConfig(Map.of()) : runtime;
        projectDirectory = projectDirectory == null
                ? Path.of("").toAbsolutePath().normalize()
                : projectDirectory.toAbsolutePath().normalize();
        applicationName = applicationName == null || applicationName.isBlank()
                ? defaultApplicationName(projectDirectory) : applicationName;
        startupTimeout = startupTimeout == null ? DEFAULT_STARTUP_TIMEOUT : startupTimeout;
        gracefulShutdownTimeout = gracefulShutdownTimeout == null
                ? DEFAULT_GRACEFUL_SHUTDOWN_TIMEOUT : gracefulShutdownTimeout;
        debounce = debounce == null ? DEFAULT_DEBOUNCE : debounce;
        frontend = frontend == null ? FrontendConfig.none() : frontend;
        appArgs = appArgs == null ? List.of() : List.copyOf(appArgs);
        environment = environment == null || environment.isBlank() ? "local" : environment.strip();
        applications = applications == null ? List.of() : applications.stream()
                .filter(value -> value != null && !value.isBlank()).map(String::strip).distinct().toList();
        if (gatewayPort < 0 || gatewayPort > 65535) {
            throw new IllegalArgumentException("gatewayPort must be between 0 and 65535");
        }
        idpMode = idpMode == null ? IdpMode.MANAGED : idpMode;
        applicationConfig = applicationConfig == null ? Map.of() : Map.copyOf(applicationConfig);
        idleTimeout = validateLifecycleTimeout(idleTimeout, DEFAULT_IDLE_TIMEOUT, "idleTimeout");
        profile = profile == null || profile.isBlank() ? null : profile.strip();
        if (!backendEnabled) {
            frontend = frontend.withBackendPaths(List.of());
        }
        frontends = normalizeFrontends(frontend, frontends);
        if (!backendEnabled) {
            frontends = frontends.stream().map(candidate -> new RoutedFrontend(
                    candidate.id(), candidate.path(), candidate.config().withBackendPaths(List.of()))).toList();
        }
        if (!frontends.isEmpty()) {
            frontend = frontends.stream().filter(candidate -> "/".equals(candidate.path()))
                    .findFirst().orElseThrow().config();
        }
        projects = backendEnabled
                ? normalizeProjects(projectDirectory, mainClass, applicationName, namespace,
                                    fastCompilerEnabled, applications, applicationConfig, projects)
                : List.of();
        services = services == null ? Map.of()
                : Collections.unmodifiableMap(new java.util.LinkedHashMap<>(services));
        if (ingress != null) {
            DevServiceConfig service = services.get(ingress.service());
            if (service == null || !service.managed() || service.url() == null) {
                throw new IllegalArgumentException("publicIngress must select a managed service with a url");
            }
        }
        applicationConfig.forEach((id, value) -> {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("applicationConfig keys must not be blank");
            }
            if (value == null || value.application() == null || value.application().isBlank()) {
                throw new IllegalArgumentException("applicationConfig." + id + ".application must be configured");
            }
        });
        Objects.requireNonNull(projectDirectory, "projectDirectory must not be null");
        if (!backendEnabled && frontends.isEmpty()) {
            throw new IllegalArgumentException("A frontend-only dev environment requires a frontend");
        }
    }

    public DevServerConfig(
        Path projectDirectory,
        String mainClass,
        String applicationName,
        String namespace,
        boolean watch,
        boolean compileOnStart,
        boolean testsEnabled,
        Duration startupTimeout,
        Duration gracefulShutdownTimeout,
        Duration debounce,
        FrontendConfig frontend,
        List<String> appArgs,
        boolean fastCompilerEnabled,
        String environment,
        List<String> applications,
        int gatewayPort,
        IdpMode idpMode,
        Map<String, DevApplicationConfig> applicationConfig,
        Duration idleTimeout,
        String profile,
        List<RoutedFrontend> frontends,
        List<DevBuildProject> projects,
        Map<String, DevServiceConfig> services,
        boolean backendEnabled,
        DevIngressConfig ingress
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled, environment,
             applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends, projects,
             services, backendEnabled, ingress, null);
    }

    public DevServerConfig(
        Path projectDirectory,
        String mainClass,
        String applicationName,
        String namespace,
        boolean watch,
        boolean compileOnStart,
        boolean testsEnabled,
        Duration startupTimeout,
        Duration gracefulShutdownTimeout,
        Duration debounce,
        FrontendConfig frontend,
        List<String> appArgs,
        boolean fastCompilerEnabled,
        String environment,
        List<String> applications,
        int gatewayPort,
        IdpMode idpMode,
        Map<String, DevApplicationConfig> applicationConfig,
        Duration idleTimeout,
        String profile,
        List<RoutedFrontend> frontends,
        List<DevBuildProject> projects,
        Map<String, DevServiceConfig> services,
        boolean backendEnabled
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled, environment,
             applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends, projects,
             services, backendEnabled, null);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode,
            Map<String, DevApplicationConfig> applicationConfig,
            Duration idleTimeout,
            String profile,
            List<RoutedFrontend> frontends,
            List<DevBuildProject> projects,
            Map<String, DevServiceConfig> services
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends,
             projects, services, true);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode,
            Map<String, DevApplicationConfig> applicationConfig,
            Duration idleTimeout,
            String profile,
            List<RoutedFrontend> frontends,
            List<DevBuildProject> projects
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends,
             projects, Map.of(), true);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode,
            Map<String, DevApplicationConfig> applicationConfig,
            Duration idleTimeout
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, applicationConfig, idleTimeout, null, null, null);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode,
            Map<String, DevApplicationConfig> applicationConfig,
            Duration idleTimeout,
            String profile,
            List<RoutedFrontend> frontends
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends,
             null);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             "local", List.of(), 0, IdpMode.MANAGED, Map.of(), DEFAULT_IDLE_TIMEOUT);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, false, "local", List.of(), 0,
             IdpMode.MANAGED, Map.of(), DEFAULT_IDLE_TIMEOUT);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, Map.of(), DEFAULT_IDLE_TIMEOUT);
    }

    public DevServerConfig(
            Path projectDirectory,
            String mainClass,
            String applicationName,
            String namespace,
            boolean watch,
            boolean compileOnStart,
            boolean testsEnabled,
            Duration startupTimeout,
            Duration gracefulShutdownTimeout,
            Duration debounce,
            FrontendConfig frontend,
            List<String> appArgs,
            boolean fastCompilerEnabled,
            String environment,
            List<String> applications,
            int gatewayPort,
            IdpMode idpMode,
            Map<String, DevApplicationConfig> applicationConfig
    ) {
        this(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart, testsEnabled,
             startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
             environment, applications, gatewayPort, idpMode, applicationConfig, DEFAULT_IDLE_TIMEOUT);
    }

    public static DevServerConfig defaults(Path projectDirectory) {
        return new DevServerConfig(projectDirectory, environment("FLUXZERO_MAIN_CLASS"),
                                   environment("FLUXZERO_APPLICATION_NAME"),
                                   environment("FLUXZERO_NAMESPACE"),
                                   true, true, true, DEFAULT_STARTUP_TIMEOUT,
                                   DEFAULT_GRACEFUL_SHUTDOWN_TIMEOUT, DEFAULT_DEBOUNCE,
                                   FrontendConfig.none(), List.of(), false);
    }

    public static DevServerConfig fromArgs(String[] args) {
        ParsedArgs parsed = ParsedArgs.parse(args);
        Path projectDirectory = parsed.path("project-dir", parsed.path("dir", Path.of("")));
        projectDirectory = projectDirectory.toAbsolutePath().normalize();
        DevProjectConfig.Selection projectSelection = DevProjectConfig.load(projectDirectory).select(
                parsed.value("profile", environment("FLUXZERO_DEV_PROFILE")));
        DevProjectConfig project = projectSelection.config();
        boolean backendEnabled = !Boolean.TRUE.equals(project.frontendOnly());
        boolean noFrontend = parsed.flag("no-frontend");
        if (!backendEnabled && noFrontend) {
            throw new DevServerStartupException("frontendOnly cannot be combined with --no-frontend");
        }
        String frontendCommand = parsed.value("frontend-command");
        String frontendUrl = parsed.value("frontend-url");
        String frontendDirectory = parsed.value("frontend-directory");
        String frontendSetupCommand = parsed.value("frontend-setup-command");
        boolean explicitFrontend = frontendCommand != null || frontendUrl != null;
        if (!noFrontend && !explicitFrontend && project.frontends().isEmpty()) {
            frontendCommand = project.frontend().command();
            frontendUrl = project.frontend().url();
        }
        if (!noFrontend && frontendCommand != null) {
            frontendDirectory = firstNonBlank(frontendDirectory, project.frontend().directory());
            frontendSetupCommand = firstNonBlank(frontendSetupCommand, project.frontend().setupCommand());
        }
        if (!noFrontend && frontendCommand == null
            && (frontendDirectory != null || frontendSetupCommand != null)) {
            throw new DevServerStartupException(
                    "--frontend-directory and --frontend-setup-command require a managed frontend command");
        }
        FrontendConfig frontend = noFrontend ? FrontendConfig.none() : frontendCommand != null
                ? FrontendConfig.command(frontendCommand).withLaunchSetup(frontendDirectory, frontendSetupCommand)
                : frontendUrl == null ? FrontendConfig.none() : FrontendConfig.externalUrl(frontendUrl);
        if (!noFrontend && frontend.mode() != FrontendConfig.Mode.NONE) {
            frontend = frontend.withReadinessPath(project.frontend().readinessPath());
        }
        if (!backendEnabled && !parsed.values("backend-path").isEmpty()) {
            throw new DevServerStartupException("frontendOnly cannot be combined with --backend-path");
        }
        List<String> backendPaths = backendEnabled ? backendPaths(project, parsed.values("backend-path")) : List.of();
        if (!backendEnabled || !backendPaths.isEmpty()) {
            frontend = frontend.withBackendPaths(backendPaths);
        }
        List<RoutedFrontend> frontends = noFrontend ? List.of()
                : explicitFrontend || project.frontends().isEmpty()
                        ? frontend.mode() == FrontendConfig.Mode.NONE ? List.of()
                        : List.of(new RoutedFrontend("frontend", "/", frontend))
                        : routedFrontends(project.frontends(), backendPaths);
        List<String> applications = parsed.values("app");
        if (applications.isEmpty()) {
            applications = environmentList("FLUXZERO_DEV_APPS");
        }
        if (applications.isEmpty()) {
            applications = project.apps();
        }
        if (!project.projects().isEmpty() && (parsed.value("main-class") != null
                                              || parsed.value("application-name") != null
                                              || parsed.value("namespace") != null
                                              || !parsed.values("app").isEmpty()
                                              || environment("FLUXZERO_MAIN_CLASS") != null
                                              || environment("FLUXZERO_APPLICATION_NAME") != null
                                              || environment("FLUXZERO_NAMESPACE") != null
                                              || !environmentList("FLUXZERO_DEV_APPS").isEmpty())) {
            throw new DevServerStartupException(
                    "Composed projects require app selection, main class, application name and namespace "
                    + "to be configured per project in " + DevProjectConfig.FILE);
        }
        boolean fastCompiler = parsed.flag("fast-compiler") || "fast".equals(parsed.value("compile-mode"))
                               || Boolean.TRUE.equals(project.fastCompiler());
        String mainClass = parsed.value("main-class", firstNonBlank(
                environment("FLUXZERO_MAIN_CLASS"), project.mainClass()));
        String applicationName = parsed.value("application-name", firstNonBlank(
                environment("FLUXZERO_APPLICATION_NAME"), project.applicationName()));
        String namespace = parsed.value("namespace", firstNonBlank(
                environment("FLUXZERO_NAMESPACE"), project.namespace()));
        if (!backendEnabled && (mainClass != null || applicationName != null || namespace != null
                                || !applications.isEmpty())) {
            throw new DevServerStartupException(
                    "frontendOnly cannot be combined with application selection or application overrides");
        }
        List<DevBuildProject> projects = backendEnabled
                ? configuredProjects(
                        projectDirectory, project, mainClass, applicationName, namespace, fastCompiler, applications)
                : List.of();
        int gatewayPort = parsed.integer("port", parsed.integer("gateway-port", environmentInteger(
                "FLUXZERO_DEV_PORT", project.port() == null ? 0 : project.port())));
        return new DevServerConfig(
                projectDirectory,
                mainClass,
                applicationName,
                namespace,
                backendEnabled && !parsed.flag("no-watch"),
                backendEnabled && !parsed.flag("no-compile-on-start"),
                backendEnabled && !parsed.flag("no-tests"),
                parsed.durationMillis("startup-timeout-ms", DEFAULT_STARTUP_TIMEOUT),
                parsed.durationMillis("graceful-shutdown-timeout-ms", DEFAULT_GRACEFUL_SHUTDOWN_TIMEOUT),
                parsed.durationMillis("debounce-ms", DEFAULT_DEBOUNCE),
                frontend,
                parsed.values("app-arg"),
                fastCompiler,
                parsed.value("environment", firstNonBlank(
                        environment("FLUXZERO_ENVIRONMENT"), project.environment(), "local")),
                applications,
                gatewayPort,
                parsed.flag("no-idp") ? IdpMode.EXTERNAL
                        : IdpMode.parse(parsed.value("idp", firstNonBlank(
                                environment("FLUXZERO_DEV_IDP"), project.idp(), "managed"))),
                project.applicationConfig(),
                lifecycleDuration(parsed.value("idle-timeout", project.lifecycle().idleTimeout()),
                                  DEFAULT_IDLE_TIMEOUT, "idleTimeout"),
                projectSelection.profile(),
                frontends,
                projects,
                configuredServices(project.services()),
                backendEnabled, project.publicIngress() == null ? null : new DevIngressConfig(
                        project.publicIngress(), project.gateway() == null ? null : project.gateway().host(),
                        project.gateway() == null ? null : project.gateway().bindAddress()), project.runtime());
    }

    List<ApplicationSelection> applicationSelections() {
        return applications.stream().map(id -> {
            DevApplicationConfig named = applicationConfig.get(id);
            return named == null
                    ? new ApplicationSelection(id, id, null, null, Map.of(), Map.of())
                    : new ApplicationSelection(id, named.application(), named.applicationName(),
                                               named.namespace(), named.env(), named.secrets());
        }).toList();
    }

    record ApplicationSelection(String id, String selector, String applicationName, String namespace,
                                Map<String, String> env, Map<String, String> secrets) {
    }

    /** Whether any configured project requires fresh successful tests before application activation. */
    public boolean testsBeforeActivation() {
        return projects.stream().anyMatch(DevBuildProject::testsBeforeActivation);
    }

    /** Returns a configuration applying the activation policy to every configured project. */
    public DevServerConfig withTestsBeforeActivation(boolean required) {
        List<DevBuildProject> configured = projects.stream().map(p -> new DevBuildProject(p.id(), p.directory(),
                p.mainClass(), p.applicationName(), p.namespace(), p.fastCompilerEnabled(), p.applications(),
                p.applicationConfig(), required)).toList();
        return new DevServerConfig(projectDirectory, mainClass, applicationName, namespace, watch, compileOnStart,
                testsEnabled, startupTimeout, gracefulShutdownTimeout, debounce, frontend, appArgs, fastCompilerEnabled,
                environment, applications, gatewayPort, idpMode, applicationConfig, idleTimeout, profile, frontends,
                configured, services, backendEnabled, ingress, runtime);
    }

    DevServerConfig forProject(DevBuildProject project) {
        boolean environmentRoot = project.directory().equals(projectDirectory);
        return new DevServerConfig(
                project.directory(), project.mainClass(), project.applicationName(), project.namespace(),
                watch, compileOnStart, testsEnabled, startupTimeout, gracefulShutdownTimeout, debounce,
                environmentRoot ? frontend : FrontendConfig.none(), appArgs, project.fastCompilerEnabled(),
                environment, project.applications(), 0, idpMode, project.applicationConfig(), idleTimeout, profile,
                environmentRoot ? frontends : List.of(), List.of(project), services, true, null, runtime);
    }

    private static List<DevBuildProject> configuredProjects(
            Path environmentRoot, DevProjectConfig config, String mainClass, String applicationName,
            String namespace, boolean fastCompiler, List<String> applications
    ) {
        if (config.projects().isEmpty()) {
            return List.of(new DevBuildProject(
                    "project", environmentRoot, mainClass, applicationName, namespace, fastCompiler,
                    applications, config.applicationConfig(), !Boolean.FALSE.equals(config.testsBeforeActivation())));
        }
        return config.projects().entrySet().stream().map(entry -> {
            DevProjectConfig.Project project = entry.getValue();
            Path configured = Path.of(project.directory());
            Path directory = configured.isAbsolute() ? configured : environmentRoot.resolve(configured);
            return new DevBuildProject(
                    entry.getKey(), directory, project.mainClass(), project.applicationName(), project.namespace(),
                    fastCompiler || Boolean.TRUE.equals(project.fastCompiler()), project.apps(),
                    project.applicationConfig(), !Boolean.FALSE.equals(project.testsBeforeActivation() == null
                            ? config.testsBeforeActivation() : project.testsBeforeActivation()));
        }).toList();
    }

    private static Map<String, DevServiceConfig> configuredServices(
            Map<String, DevProjectConfig.Service> configured
    ) {
        if (configured.isEmpty()) {
            return Map.of();
        }
        Map<String, DevServiceConfig> result = new java.util.LinkedHashMap<>();
        configured.forEach((id, service) -> {
            Map<String, Integer> ports = new java.util.LinkedHashMap<>();
            service.ports().forEach((name, value) -> ports.put(
                    name, "dynamic".equalsIgnoreCase(value.strip()) ? 0 : Integer.parseInt(value.strip())));
            DevProjectConfig.Readiness configuredReadiness = service.readiness();
            String readinessHttp = !configuredReadiness.configured()
                    ? service.url() : configuredReadiness.http();
            Duration timeout = lifecycleDuration(
                    configuredReadiness.timeout(), DevServiceConfig.DEFAULT_STARTUP_TIMEOUT,
                    "services." + id + ".readiness.timeout");
            result.put(id, new DevServiceConfig(
                    service.command(), service.stopCommand(), service.url(), service.directory(), ports, service.env(),
                    new DevServiceConfig.Readiness(readinessHttp, configuredReadiness.tcp(),
                            DevServiceConfig.compilePattern(configuredReadiness.log(),
                                                            "services." + id + ".readiness.log"), timeout),
                    service.output().redact().stream().map(pattern -> DevServiceConfig.compilePattern(
                            pattern, "services." + id + ".output.redact")).toList(), service.setupCommand(), service.container()));
        });
        return Collections.unmodifiableMap(result);
    }

    private static List<DevBuildProject> normalizeProjects(
            Path projectDirectory, String mainClass, String applicationName, String namespace,
            boolean fastCompiler, List<String> applications, Map<String, DevApplicationConfig> applicationConfig,
            List<DevBuildProject> configured
    ) {
        List<DevBuildProject> result = configured == null || configured.isEmpty()
                ? List.of(new DevBuildProject("project", projectDirectory, mainClass, applicationName, namespace,
                                              fastCompiler, applications, applicationConfig))
                : List.copyOf(configured);
        Map<String, DevBuildProject> ids = new java.util.LinkedHashMap<>();
        Map<Path, DevBuildProject> directories = new java.util.LinkedHashMap<>();
        result.forEach(project -> {
            if (ids.putIfAbsent(project.id(), project) != null) {
                throw new IllegalArgumentException("duplicate project id: " + project.id());
            }
            if (directories.putIfAbsent(project.directory(), project) != null) {
                throw new IllegalArgumentException("duplicate project directory: " + project.directory());
            }
        });
        return result;
    }

    private static List<RoutedFrontend> routedFrontends(
            Map<String, DevProjectConfig.Frontend> configured, List<String> backendPaths
    ) {
        return configured.entrySet().stream().map(entry -> {
            DevProjectConfig.Frontend value = entry.getValue();
            FrontendConfig frontend = value.command() != null
                    ? FrontendConfig.command(value.command()).withLaunchSetup(value.directory(), value.setupCommand())
                    : FrontendConfig.externalUrl(value.url());
            frontend = frontend.withBackendPaths(backendPaths).withReadinessPath(value.readinessPath());
            return new RoutedFrontend(entry.getKey(), value.path(), frontend);
        }).toList();
    }

    private static List<String> backendPaths(DevProjectConfig project, List<String> commandLinePaths) {
        LinkedHashSet<String> result = new LinkedHashSet<>(FrontendConfig.DEFAULT_BACKEND_PATHS);
        result.addAll(project.backendPaths());
        result.addAll(project.frontend().backendPaths());
        project.frontends().values().forEach(frontend -> result.addAll(frontend.backendPaths()));
        result.addAll(commandLinePaths);
        return List.copyOf(result);
    }

    private static List<RoutedFrontend> normalizeFrontends(
            FrontendConfig frontend, List<RoutedFrontend> configured
    ) {
        List<RoutedFrontend> result = configured == null
                ? frontend.mode() == FrontendConfig.Mode.NONE ? List.of()
                : List.of(new RoutedFrontend("frontend", "/", frontend))
                : List.copyOf(configured);
        Map<String, RoutedFrontend> ids = new java.util.LinkedHashMap<>();
        Map<String, RoutedFrontend> paths = new java.util.LinkedHashMap<>();
        result.forEach(candidate -> {
            if (ids.putIfAbsent(candidate.id(), candidate) != null) {
                throw new IllegalArgumentException("duplicate frontend id: " + candidate.id());
            }
            if (paths.putIfAbsent(candidate.path(), candidate) != null) {
                throw new IllegalArgumentException("duplicate frontend path: " + candidate.path());
            }
        });
        if (!result.isEmpty() && !paths.containsKey("/")) {
            throw new IllegalArgumentException("frontends must include a root frontend mounted at /");
        }
        return result;
    }

    private static String environment(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? null : value;
    }

    private static String environment(String name, String defaultValue) {
        String value = environment(name);
        return value == null ? defaultValue : value;
    }

    private static List<String> environmentList(String name) {
        String value = environment(name);
        return value == null ? List.of() : java.util.Arrays.stream(value.split(","))
                .map(String::strip).filter(item -> !item.isEmpty()).toList();
    }

    private static int environmentInteger(String name, int defaultValue) {
        String value = environment(name);
        return value == null ? defaultValue : Integer.parseInt(value);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String defaultApplicationName(Path projectDirectory) {
        Path fileName = projectDirectory.toAbsolutePath().normalize().getFileName();
        return fileName == null ? "fluxzero-dev-app" : fileName.toString();
    }

    static Duration lifecycleDuration(String value, Duration defaultValue, String name) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String normalized = value.strip().toLowerCase(java.util.Locale.ROOT);
        if (normalized.equals("disabled") || normalized.equals("off") || normalized.equals("none")) {
            return Duration.ZERO;
        }
        try {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)(ms|s|m|h|d)")
                    .matcher(normalized);
            Duration duration;
            if (matcher.matches()) {
                long amount = Long.parseLong(matcher.group(1));
                duration = switch (matcher.group(2)) {
                    case "ms" -> Duration.ofMillis(amount);
                    case "s" -> Duration.ofSeconds(amount);
                    case "m" -> Duration.ofMinutes(amount);
                    case "h" -> Duration.ofHours(amount);
                    case "d" -> Duration.ofDays(amount);
                    default -> throw new IllegalStateException("Unexpected duration unit");
                };
            } else {
                duration = Duration.parse(value.strip());
            }
            return validateLifecycleTimeout(duration, defaultValue, name);
        } catch (RuntimeException e) {
            throw new DevServerStartupException(
                    name + " must be a duration such as 30m, 24h, PT24H, or disabled", e);
        }
    }

    private static Duration validateLifecycleTimeout(Duration value, Duration defaultValue, String name) {
        Duration result = value == null ? defaultValue : value;
        if (result.isNegative()) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
        return result;
    }

    private record ParsedArgs(Map<String, List<String>> values) {
        private static ParsedArgs parse(String[] args) {
            java.util.LinkedHashMap<String, List<String>> values = new java.util.LinkedHashMap<>();
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if (!arg.startsWith("--")) {
                    throw new IllegalArgumentException("Unexpected argument: " + arg);
                }
                String option = arg.substring(2);
                String value = null;
                int separator = option.indexOf('=');
                if (separator >= 0) {
                    value = option.substring(separator + 1);
                    option = option.substring(0, separator);
                } else if (i + 1 < args.length && ("app-arg".equals(option) || !args[i + 1].startsWith("--"))) {
                    value = args[++i];
                }
                values.computeIfAbsent(option, ignored -> new ArrayList<>());
                if (value != null) {
                    values.get(option).add(value);
                }
            }
            return new ParsedArgs(values);
        }

        boolean flag(String name) {
            return values.containsKey(name) && values.get(name).isEmpty();
        }

        String value(String name) {
            return value(name, null);
        }

        String value(String name, String defaultValue) {
            List<String> optionValues = values.get(name);
            return optionValues == null || optionValues.isEmpty() ? defaultValue : optionValues.getLast();
        }

        List<String> values(String name) {
            return values.getOrDefault(name, List.of());
        }

        Path path(String name, Path defaultValue) {
            String value = value(name);
            return value == null ? defaultValue : Path.of(value);
        }

        Duration durationMillis(String name, Duration defaultValue) {
            String value = value(name);
            return value == null ? defaultValue : Duration.ofMillis(Long.parseLong(value));
        }

        int integer(String name, int defaultValue) {
            String value = value(name);
            return value == null ? defaultValue : Integer.parseInt(value);
        }
    }
}

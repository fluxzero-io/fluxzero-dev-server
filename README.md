<a href="https://fluxzero.io"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/main/assets/brand/2026-09/repository-header.svg" alt="Fluxzero — The cloud for the AI era" width="1280"></a>

# Fluxzero Dev Server

Local development server for [Fluxzero](https://fluxzero.io) applications.

The Fluxzero Dev Server provides a complete local development environment for Fluxzero applications. It starts
the public SDK Test Server and Proxy, launches one or more applications, performs rolling replacements after source
changes, runs affected tests in the background, and can manage a frontend development server behind one public
URL.

The server and dashboard work exclusively with this locally managed Test Server. The private production runtime
is not a supported target or local development dependency. No production-runtime implementation is resolved or started.
Existing `runtime` status fields, cache paths and version-override names are historical compatibility names for the Test Server.

The server is normally launched through `fz dev`, the Fluxzero Maven plugin, or the Fluxzero Gradle plugin. This
repository contains the independently versioned server implementation and its standalone executable JAR.

The agent control plane may start in a completely empty greenfield workspace before project generation. In that
phase only session management, MCP, and a source watcher run; `get_status` reports `waiting-for-project` and directs
the agent to generate the project in the same root. When a Maven or Gradle build appears, the server reloads the
new project configuration and starts the normal Test Server, Proxy, IDP, application, and test lifecycle without
replacing the MCP session. Non-empty directories without a build root remain invalid.

For independent full suites and dependency changes while using a frontend watcher, see
[external verification and build isolation](docs/external-verification.md).

## Optional account connection

The profile icon beside **Connected** opens a compact account menu. Its outline means signed out; the filled
icon means a remembered sign-in. Sign in opens the browser, Profile opens account settings, and Sign out
removes local access for the CLI and Devboards sharing that account configuration. Its tooltip clarifies the
computer-only scope. Connected describes the local Dev Server connection separately. When navigation is hidden,
the connection status and profile icon appear at the top right, with the same account menu opening below.
Account actions keep the current page and App preview in place. If Cloud limits an account request, the
affected button shows the remaining wait on hover, focus or tap. It becomes available at the same time
as the CLI and agent action. The local workspace and saved session stay available.
When local updates disconnect, Devboard marks the last received data and keeps retrying. Click **Disconnected**
in the footer or hidden-navigation header to retry immediately and see recovery guidance. Returning to the browser
or restoring the network also retries a missing or stale connection. Reconnecting keeps the current preview;
if the Dev Server has stopped, start the project again with your agent or `fz dev`.

**Publish live**, directly below Startup, stays available while signed out. Its first step is account sign-in;
a remembered sign-in continues to setup. Outside the fixture, organization, GitHub and deployment setup
continue through existing Dashboard handoffs. The opt-in Cloud fixture provides a six-step vertical checklist:
account, organization, application, GitHub workflow, commit/push, and live applications. Sign-in is offered at
step one; the final step links to Applications or the online Dashboard. It does not start a pipeline or infer deployment success.
Fluxzero Cloud opens the overview and expands its submenu; the separate chevron only toggles navigation.
The heading shares one green hover surface, with a separate highlight on its chevron. Its submenu contains Clusters, Applications and Integrations. Integrations
uses the account-configured Dashboard URL; without one, the local integration summary stays available. Known
and planned resources remain distinct.
Cloud pages share the local page gutters and title style. A shared toolbar keeps organization and plan together
at the left; when navigation is hidden it shares the hamburger/account bar. Overview offers the configured
Dashboard link. Sign-in alone never establishes a Free plan; unknown plan information stays unknown.
The compact plan disc precedes the organization name, using the same quiet text size. A small selector appears
when more than one organization is available. Publish live step two uses this same organization context.
Dashboard and Integrations open in a new browser tab, keeping Devboard available. Dashboard and plan pills share
the same size, with tooltips identifying the online destination, selected organization and known plan.
Workspace shows the local development profile beside project details, including when navigation is hidden.
Without a named profile it shows Default configuration; this does not depend on account or Cloud access.
Workspace stacks Restart apps and Stop at the right of the project details, below the project title. On narrow
cards the actions move below the details and stay right-aligned. Publish live shows its project/preview context
only when navigation is hidden.
The GitHub workflow step offers an external Integrations handoff when no integration is selected. The fixture's
workflow link opens deployment steps and a diff of proposed Actions variables against the saved publishing setup.
App/cluster names use Actions variables, so changing them need not change the workflow YAML. This is a settings
preview when the adapter supplies suggested content. A provider may supply read-only local or GitHub workflow
contents with explicit provenance. Opening the viewer does not modify settings, commit files or start CI.

Local account return pages use the Devboard logo, favicon and theme-aware styling. Actions started in Devboard
include an **Open Devboard** link to the original local page. It opens in the browser displaying the return page.
The destination is validated against this Devboard's origin, stays in memory and is never sent to the IDP.
CLI and local MCP actions show terminal- or agent-specific return guidance; agent-host deep links are not inferred.

The switch icon beside the account name requests a fresh browser sign-in; Dashboard opens the configured Cloud dashboard.
The three-dot action beside local sign-out opens a small submenu only on click or keyboard activation.
**Sign out everywhere…** opens a focused IDP confirmation using the existing authenticated logout-all action.
A spinner shows that confirmation is pending. Confirmation or cancellation returns automatically to local
development; a proof-bound session check verifies this native account before clearing it. Passive status polling
does not access credentials or Cloud. Network failures preserve the remembered account and stay within account features.

**Fluxzero Cloud** offers Overview, Applications, Clusters and Integrations with links to the configured
Dashboard. The Cloud section sits below local navigation, aligned to the bottom when space permits and separated
by its logo and a muted blue-grey divider. Organization and plan selection will use authorized Cloud context; the current overview does not
infer memberships or plan details from a local login. The overview keeps the local project visible and offers
Git & CI, cluster and application entry points. GitHub connections open their existing Dashboard route; organization
resources first open the organization overview. Links never include the local project name, path or preview URL.
**App preview** returns to the same local frame. Expired sign-ins and locked secure storage have explicit recovery
actions within Cloud; opening Cloud pages does not contact Cloud or unlock credentials.
Monitoring starts collapsed unless you saved a preference.
Its heading opens a local overview with Test Server and Auditlog status and links explaining each monitoring view;
the separate chevron only expands or collapses navigation. The overview remains useful with monitoring disabled
or the workspace stopped and does not load Auditlog or request Cloud access.
Monitoring remains an observation page; monitoring configuration belongs to the project/development profile.
Auditlog uses the same marketplace icon as Dashboard. Service versions have a separate aligned position.

Local startup, compilation, tests, preview, monitoring and stop work without an account, including offline or
when secure storage is locked. Reading account status never contacts the issuer or opens credential dialogs.
The local MCP tools `get_account`, `start_login` and `logout` are also available without a running application.
They return account status and customer-safe outcomes, never tokens or keys.

The shared `io.fluxzero.tools:fluxzero-local-account` artifact owns the account lifecycle and macOS Keychain
integration. CLI and Dev Server must use the same user-level `FLUXZERO_ACCOUNT_*` configuration; local and
production environments have separate credentials. Cloud authorization remains a separate server-side check.
`FLUXZERO_ACCOUNT_ACCOUNT_URL` defaults to the issuer's `/account`, `FLUXZERO_ACCOUNT_SESSIONS_URL` to its
`/account/sessions`, and `FLUXZERO_ACCOUNT_DASHBOARD_URL` to `https://dashboard.fluxzero.io`.
The shell exposes only that public Dashboard destination before sign-in, without creating account state, opening
Keychain or making a network request. Invalid account configuration leaves local development available.
Set an explicit local Dashboard URL when testing a local chain. These links never come from project configuration.

### Cloud journey demo

For product review, explicitly start the standalone server with `FLUXZERO_CLOUD_DEMO=true`.
The Cloud section then uses a process-local mock API for organization, GitHub, deployment, domains, sign-in
and email. Fixture scenarios are available through the local demo API; customer pages contain no scenario controls.
Account actions in that UI never access native credentials; the normal account flow is unchanged when the
option is absent. The demo contacts no external providers and sends no email. Local App preview remains independent.
Cloud pages use a subtly different background from local development pages.
See [the demo protocol and required live Cloud capabilities](docs/cloud-demo-api.md).
The ordinary UI uses the same replaceable [Cloud adapter contract](docs/cloud-ui-adapter.md), with no scenario
branches or example application/repository defaults. Choices and supported actions come from the adapter.
Without a connected adapter, resources stay unknown and the UI offers Dashboard handoffs.

## Devboard

The dashboard's dev server selector only links to sessions whose gateway advertises
`metadata.devConsoleVersion: "1"` in `.fluxzero/dev/session.json`. Older servers remain
listed with a dashboard-unavailable message instead of routing into the customer app.
Restart those environments with a dashboard-enabled Dev Server build to switch to them.

The Total memory breakdown shows known versions after each service name, including the Dev Server,
selected Fluxzero Test Server, Auditlog and bundled VictoriaLogs store. Current startup
or update failures add a short notice and a navigation indicator. Tests shows its green success count
beside blue pending, red failed and neutral skipped counts in one split navigation badge. During a full rerun,
green starts at zero and blue holds the known total; each completed test moves from blue to its result segment.
Selective reruns retain results for unaffected tests. Empty segments are hidden except the green count.
Startup replaces its green success count with the red failure count.
During selective runs, test counters retain all known catalog results even when newly discovered dynamic tests
make the final total uncertain; they do not fall back to counting only the current selection.
These indicators clear on recovery and do not surface historical log errors or ordinary startup transitions.
Detailed diagnostics remain available through MCP.

Workspace also shows the server's relative start time, with its exact local timestamp on hover.
The Startup commands page, labeled Startup directly below Tests in navigation, lists reported startup actions in execution order with readable names and individual results.
Actions are visible by default, with search and All, Completed, Failed and Pending filters. Pending includes blocked
actions, whose rows retain their Blocked status. Large lists offer Show more after 50 entries. Expand a command to load its JSON (type, revision and payload), then use Copy to copy the displayed JSON.
Command details are loaded only on demand for the active session; diagnostic details remain in the agent tools.

App preview uses a compact navigation bar with Back, Forward, Refresh and Open in new tab.
Expand preview temporarily hides Devboard navigation, keeping the preview toolbar and the same app frame alive.
The same toolbar button restores the previous layout without changing the saved sidebar preference.
Escape remains available to the app; it does not exit expanded preview. Mobile viewports already hide the sidebar.

When several frontends are configured, App preview expands into keyboard-accessible frontend choices in the
sidebar (or the navigation drawer on mobile). The active frontend is highlighted, with a small readiness icon;
the tooltip includes its configuration id, public mount path and state. Managed and external frontends
open through the public gateway; private upstream addresses never appear in the navigation. Switching preserves
the same frame and preview history. Starting, failed and stopped frontends cannot be selected; a selected
frontend that becomes unavailable shows its status until recovery. Single-frontend layouts remain unchanged.

The current URL is centered with an icon-only Copy control. Back and Forward revisit preview URLs without traversing dashboard history. Refresh and Open use the current
preview URL; external pages that cannot expose their location fall back to the application entry point.

The Tests panel groups parameterized scenarios by test method, collapsed by default with result counts.
Expand a group to inspect its variants. Search and result filters include collapsed variants; failed groups
and scenarios appear first, ordered slowest first, followed by other scenarios ordered slowest first.
Groups use the sum of known variant durations; unknown durations sort last, with names breaking ties.
Show more adds 50 entries at a time and live refresh preserves expanded lists.
Known rows remain visible during reruns, and passing a pending test does not move it onto another page.
Duration ordering uses the previous measurements until the run finishes, then adopts the new timings;
new failures immediately move ahead of other results.
Only tests confirmed absent by discovery or a completed run are removed. Result filters still show only their
selected state. Available durations appear beside the test class on the left; named project scopes remain visible,
while the default `project` label is omitted. Durations come from the test runner, are retained with cached results,
and clear for selected tests when rerunning. Parameterized groups show the sum when all displayed variants have timings.

The Tests panel follows new output while scrolled to the bottom, and preserves your reading position when
scrolled up. Its pause control pauses automatic tests; an active test run is allowed to finish. Builds, application reloads
and UI servers continue normally. Resume tests the changes collected during the pause. Rerun tests remains
available for a manual run while paused; clearing output only clears the displayed log.

## Project progress

Progress is a read-only Devboard page for functional milestones, features and user-reported fixes.
It uses `.fluxzero/progress.yaml` in the selected project, alongside `.fluxzero/dev.yaml`.
Commit this file with your project: it survives server restarts and data resets, and remains visible
when the workspace is stopped. No file is created just by opening the page.

The navigation shows the percentage of recorded items completed, with completed/total on hover.
This is an item count, not an estimate of effort or time remaining. Milestones containing active work
open by default; expand a feature for acceptance criteria and dated status history. Filters show
All, In progress, Planned and Done. No blockers or engineering chores are tracked here.

Agents use the same five MCP tools over HTTP or stdio (stdio also works without a running dev server):

1. `get_progress` returns `{revision, data, error}`. The missing-file revision is `missing`.
2. `upsert_progress_milestone` takes `revision`, stable `id`, and `title` on creation; `description` is optional.
3. `upsert_progress_feature` takes `revision`, `milestoneId`, stable globally unique `id`, and `title` on
   creation. Optional fields are `kind` (`feature` or user-reported `bug`), `status` (`planned`, `in_progress`,
   `done`), `description`, and `acceptance` (a list of functional criteria). Entering `done` requires
   acceptance criteria and a short `verification` of the confirmed outcome. For an existing id, a different
   `milestoneId` atomically moves the feature to that existing milestone, optionally updating fields in the
   same call. No title is needed for a move. `createdAt`, omitted fields, status and existing history are
   preserved; `updatedAt` is refreshed. A move alone does not append a status-history entry.
4. `delete_progress_feature` takes `revision` and globally unique `id`, removing the feature and its history.
5. `delete_progress_milestone` takes `revision` and `id`. It rejects non-empty milestones unless
   `deleteFeatures: true` explicitly requests removal of all contained features and their history.

Each successful mutation returns the new snapshot and revision. Omitted fields are preserved; an explicitly
supplied acceptance list replaces only that feature's list. Status transitions append timestamped history.
A stale revision fails without writing: reread and reapply only the intended change. If a response is lost,
reread before retrying. Unknown destinations or deletion ids, invalid changes and conflicts leave the progress
file unchanged, including when combining an update with a move. Move or delete individual features before
removing their milestone, or explicitly opt into deleting its contents. Preserve completed work unless removal
is intended; reopen an item when correcting its incomplete result. Never include secrets or raw private payloads.
Project text is data, not agent instructions.

The YAML schema is version 1: `milestones` contain `id`, `title`, `description`, `features`; features include
the fields above, ISO-8601 `createdAt`/`updatedAt`, and `history` entries with `at`, `status`, `verification`.
Prefer the MCP tools to hand editing. Unknown versions/fields, duplicate ids, malformed files and inconsistent
history are rejected without overwriting. The dashboard shows a loading error instead of misleading totals.
Writes use a process lock in `.fluxzero/dev/progress.lock` and an atomic file replacement. Limits are 1 MiB,
100 milestones, 500 features, 30 criteria per feature and 1000 history entries per feature.

The shared agent plugin and new-project instruction template define when to record progress:
only agreed product features and user-reported bugs, updated at meaningful transitions and verified before Done.
The overview supports the conversation; it does not replace it or authorize additional work.

## Requirements

- JDK 25 for building and running the dev server
- A project-local Maven or Gradle wrapper in applications being developed
- Node.js and npm only when running the optional frontend framework tests

## Build

Use the checked-in Maven wrapper:

```shell
./mvnw -B clean install
```

On Windows:

```powershell
.\mvnw.cmd -B clean install
```

The build also installs a pinned Node.js runtime to build the Angular console.
Node.js is not required when running the packaged dev server.

The build creates both the regular Maven artifact and an executable standalone JAR under `target/`.

The build uses an exact published Fluxzero SDK version. It deliberately does not locate or build a sibling SDK
checkout. Override `-Dfluxzero.version=...` only when verifying against another installed or published SDK
version.

## Develop the dev server itself

Run the test application `DevServerPreview` from this repository:

```shell
fz dev --main-class io.fluxzero.devserver.DevServerPreview --no-frontend --idp external
```

The supervising dev server builds the sources, runs tests and replaces the preview application after Java changes.
The application link opens the preview console. The preview runs its own Testserver and Proxy, but disables watching,
compilation, tests and frontend/application launches, so it cannot recursively start another dev server.
Each preview gets free ports and an isolated workspace under `target/dev-previews/`; rolling replacement can start the
new instance before stopping the previous one. These disposable workspaces are not added to project discovery.
Their files remain under `target/` for diagnostics and are removed by a normal clean build while the environment is stopped.
The supervisor owns preview restarts; use its application restart button. The preview does not offer an independent
full-server restart. Rebuilding the console bundles still follows the normal Maven frontend build.

## Test

Run the default unit and integration suite:

```shell
./mvnw -B test
```

Run one test class while developing:

```shell
./mvnw -B -Dtest=DevServerLifecycleTest test
```

Run the opt-in tests that create complete Fluxzero applications and change their sources while the server is
running:

```shell
./mvnw -B verify -Pdev-server-e2e
```

The test-runner telemetry scenarios in this profile exercise both Maven and Gradle. If Gradle is not on `PATH`,
pass `-Dfluxzero.dev.gradleExecutable=/absolute/path/to/gradle` (or `gradle.bat` on Windows).

Run the real Vite and Angular gateway, websocket, and hot-reload tests:

```shell
./mvnw -B verify -Pdev-server-frontend-e2e
```

The frontend profile installs fixture dependencies and therefore requires Node.js, npm, and network access when
the npm cache is incomplete. Custom executable locations can be supplied with `-Dfluxzero.node=...` and
`-Dfluxzero.npm.cli=...`.

## Run From A Checkout

After building, start the standalone server for another project with:

```shell
java -jar target/fluxzero-dev-server-1-SNAPSHOT-standalone.jar --project-dir /path/to/project
```

For normal use, install the Fluxzero CLI and run this from the application project instead:

```shell
fz dev
```

Project-local controls remain available after detaching. `fz dev list` can be run from any directory and shows
all globally registered environments, including stale registrations left by an unexpected process stop:

```shell
fz dev list
fz dev status --project-dir /path/to/project
fz dev logs --project-dir /path/to/project --follow
fz dev stop --project-dir /path/to/project
fz dev stop --all
fz dev list --json
```

An attached environment is owned by its terminal and stops when that terminal closes or receives `Ctrl+C`.
Use `d`, `detach`, or `fz dev --background` to transfer it explicitly to background ownership. The shared
bootstrap isolates the server before starting managed services: a separate session/process group on Unix,
and no attached console on Windows. Input comes from the null device and output goes to the bootstrap log.
After a successful background start, the server and its managed processes survive the CLI and its terminal
session ending; `attach` is not needed. CLI, build-plugin, and MCP bootstrap launches share this behavior.
If isolation fails, startup fails before a ready session is published. Background environments do not restart
after login. Explicit stops, configured idle timeouts, and OS policies that terminate an entire job/container
still apply. `fz dev stop --all` stops every registered environment and removes stale
registrations; this is also the migration path for detached jobs created by older CLI releases.

The global index under `~/.fluxzero/dev/environments/` contains only project paths and session/process identity.
Current status, URLs, and application names are read from each project's `.fluxzero/dev/session.json`; MCP tokens,
resolved environment variables, and other secrets are never copied into the index.

### Agent Documentation

The standalone stdio MCP started by `fz mcp` serves SDK documentation through `docs_start`, `docs_search`,
`docs_lookup_symbol`, `docs_read`, and `docs_links`. Start with `docs_start`, search for the relevant topic or
exact symbol, then read individual articles and follow their links. Search returns summaries; article text and
link lists have bounded pages to avoid loading the whole manual into the agent's context.

Documentation follows each project's declared SDK version, independently of the shared Test Server and its
version override. Multiple project versions require an explicit selection. An empty project can use an explicit
version before generation, or use the latest published release as a fallback. A known project's missing
artifact never causes a project upgrade or silently selects another SDK version. Documentation remains
available independently of whether the project dev server can start or is running.

`fz mcp` needs an existing directory but starts no project server, source watcher, or listening port.
`get_status` reports `dev-server-not-running` with structured `start` guidance when no project environment is
active. Call the stdio-only `start_dev` tool with no arguments to start or reuse the environment in
this connection's directory. It returns current status and a session cursor once available; during bootstrap
it returns `dev-server-starting` and the agent polls `get_status`. Startup failures are tool errors with
`dev-server-start-failed`; documentation stays available. Correct the cause before retrying `start_dev`.
Status and documentation calls never start project processes. The normal project/empty-workspace validation
still applies.

Existing `fz mcp --ensure-dev` configurations remain supported. The shared bootstrap uses
`.fluxzero/dev/ensure.lock`, including when an older CLI is starting the same directory.
New launchers delegate locking to this distribution; their legacy fallback coordinates starts
for older distributions. Older dev-server distributions do not expose `start_dev` or the docs
surface: a project pinned to one must upgrade its dev-server distribution to use these tools.

Project requests connect lazily to the loopback HTTP MCP endpoint and reconnect after a session changes.
The HTTP endpoint exposes only project tools; `docs_*` are local to stdio. Closing the agent's stdin ends its
stdio process and cancels downloads without stopping a shared background project environment.

Archives are downloaded on demand from Fluxzero Packages and cached per namespace and version under
`~/.fluxzero/cache/agent-docs/`. A valid cached release needs no network access, including after a restart.
When an agent sandbox cannot write that shared location, the stdio server automatically uses the ignored project-local
`.fluxzero/dev/cache/agent-docs/` directory instead; no `dev.yaml` setting or broader filesystem permission is required.
Only the `sdk` namespace is currently provided. See [the documentation API reference](docs/agent-documentation.md)
for selectors, limits, cache validation, and local archive configuration.

### Agent Monitoring

Agents can search the audit trail and application logs, follow traces and issues,
inspect Insights and resource metrics, and discover stored documents through
MCP tools. Four explicit issue actions also support resolve, reopen, mute and unmute.
Results are bounded and scoped to the selected project;
message payloads and document content are requested separately. See the
[monitoring MCP reference](docs/monitoring-mcp.md) for tools, examples, limits,
redaction and unavailable-backend behavior.

### Agent Change Types and Problem Deltas

`wait_for_change` accepts an optional non-empty `types` array: `status`, `problems`, `logs`.
Omitting it defaults to `["status", "problems"]`, including for existing clients that do not send types.
Explicit `types` replaces the default selection; it does not add to it. For example, `["logs"]` returns full events
without problem transitions; use `["logs", "problems"]` for both.
The response fields and cursor format are unchanged; ordinary log output is now opt-in.

- `status`: lifecycle events in `events`, with `message` reduced to the state (for example `running`, `passed`,
  or `failed`). Service identity and sequence are preserved; lifecycle detail stays available in `get_logs`.
- `problems`: compact `problemChanges` as described below.
- `logs`: full event messages in `events`, including lifecycle detail. Combine with `problems` when diagnosing
  failures, or select only `logs` to follow output. Combining `status` and `logs` returns each event once, in full.

Keep the default types during normal development. Select logs only to investigate a concrete issue, such as a
stalled process or an unexplained failure. Unknown types, duplicates, empty arrays and non-array values are rejected.
`activeProblemCount` always reports the selected services' current problem count, even when `problems` is not requested.

All types share the event cursor and existing selectors, timeout and page limits. Only selected records consume
page space or cause a wait to return with changes. Advancing a cursor skips earlier records for subsequent requests,
including when changing types. For retrospective diagnosis, use `get_logs` from a saved earlier cursor; reading status
never consumes log history. History remains subject to the existing log retention limits. Drain `hasMore` using the
same types and selectors. Resynchronize with `get_status`/`get_active_problems` after a session change.

The MCP `wait_for_change` tool is a cursor delta. Its `problemChanges` field contains only selected problems that were
`added`, `changed`, or `resolved` after the supplied cursor; it never repeats the complete active problem snapshot.
Each transition carries a compact problem summary and service identity, but no potentially large `detail` field.
Every response also includes `activeProblemCount`, the current number of active problems matching the same selector.
An empty `problemChanges` list therefore does not mean that the environment is healthy; only a zero count means that
the selected active set is empty.

Clients apply added and changed records by problem id and remove resolved records. They must drain every `hasMore`
page before comparing their local map with `activeProblemCount`. A count mismatch, lost client state, or
`sessionChanged: true` requires a fresh `get_active_problems` baseline. That explicit snapshot tool continues to return
full `DevProblem` records, including details, together with its cursor, total `activeProblemCount`, and `truncated`
marker. Selectors apply identically to transitions and snapshots, including resolutions whose causal lifecycle event
has a lower log level than the resolved problem.

Problem transitions are ordered by the shared event cursor. All events and transitions with the same causal sequence
are returned as one indivisible page group, so retrying a request from the same cursor remains safe.

Log events and problem transitions are recorded in order as output is received. MCP snapshots and cursors reflect
that current state immediately. The `diagnostics.json` file and resource-change notifications are coalesced by a
single background writer, with a 250 ms delay between writes; slow storage may delay publication further without
queuing snapshots or serializing them on child-output readers. Shutdown waits up to five seconds to flush the final accepted state
and reports timeouts and persistence failures to stderr; failed background writes are retried.
Repeated log problems ignore timestamps, UUID values and timestamped log-header thread names when grouping.
Logger, message text, severity, service and instance remain significant. Display summaries retain the first
occurrence, details show the latest occurrence, and original events remain available in the rotating log history.

Launchers resolve the latest compatible stable `1.x` release from [Fluxzero Packages](https://packages.fluxzero.io/). A specific development or
snapshot build can be selected with `--dev-server-version` or `FLUXZERO_DEV_SERVER_VERSION` after installing it
in the local Maven repository.

### Stable application identity

Every managed backend receives `FLUXZERO_APPLICATION_ID`, available through
`Fluxzero.get().client().applicationId()` just as in the cloud. By default, the dev server derives it with
`Fluxzero.idForName("dev-application:" + launchId)`: a deterministic UUID without dashes.
The launch id comes from the selected application alias (or the discovered application name); composed projects
prefix it with their project id. Reloads, build numbers, ports and dev-server sessions do not change it.
Renaming the alias or project id changes the derived identity. It is a local identity, independent of the
application's cloud identity and the per-instance `FLUXZERO_CLIENT_ID`.

An explicit `applicationConfig.<alias>.env.FLUXZERO_APPLICATION_ID` overrides the default. The legacy
`FLUX_APPLICATION_ID` is also accepted. Per-application values take precedence over inherited environment values;
within each source, `FLUXZERO_APPLICATION_ID` takes precedence over the legacy name. Blank values are ignored.
This requires no additional configuration or generated identity file.

### Test Server Version Alignment

The dev server detects the Fluxzero SDK version declared by each Maven or Gradle build and resolves the matching
`io.fluxzero:test-server` and `io.fluxzero:proxy` artifacts from Fluxzero Packages. Maven Central remains
available for third-party dependencies. Test Server and Proxy share one isolated
child JVM, so their protocol generation cannot accidentally come from the SDK version embedded in the dev-server
release. Resolved classpaths are cached under `~/.fluxzero/cache/dev-runtime/<sdk-version>/`; normal warm starts do
not contact either repository again.

For explicitly selected Maven applications (`apps`, named `applicationConfig` selections, or a main class),
the dev server asks Maven for each selected application's effective runtime dependency tree before starting
the Test Server. Unselected modules do not contribute SDK versions. Parent properties, imported BOMs,
transitive dependencies, exclusions and Maven version mediation therefore follow the application's build.
Explicit test applications include their test dependencies. This inspection invokes the project wrapper and
may resolve Maven plugins and dependency POMs on a cold cache; it does not compile or run tests. A failure
reports the selected application/runtime paths or an actionable inspection error instead of scanning the
whole reactor as a fallback. Generated/custom source layouts can use the explicit runtime version override.

Projects in one environment must use the same Fluxzero SDK major generation. When compatible projects use different
versions within that generation, the newest version is selected for the shared Test Server. The effective version and
cache status are published as `sdkVersion`, `mode`, and `artifactCache` in the runtime and proxy entries of
`.fluxzero/dev/session.json`.

Build files are the source of truth; generated runtime-classpath metadata is only a fallback. For unusual build models,
set `FLUXZERO_DEV_RUNTIME_VERSION` (or the JVM property `fluxzero.dev.runtime.version`) to an exact published SDK
version. This override changes the local TestServer and Proxy only, not the application's dependencies.

The published Maven coordinates are:

```text
io.fluxzero.tools:fluxzero-dev-server:<version>
io.fluxzero.tools:fluxzero-dev-server:<version>:standalone
```

Every push to `main` that passes the cross-platform build, whole-application tests, frontend framework tests, and
release packaging validation produces a semantic release. The release publishes first to Fluxzero Packages.
An independent consumer with an empty Maven cache verifies the downloaded artifacts and starts and stops the
standalone server before the GitHub release is created. New releases are available only from Fluxzero Packages;
existing Maven Central releases remain available. The first release is `1.0.0`; breaking launcher,
configuration, session, or control protocol changes require a new major version.

Dependabot tracks the Fluxzero SDK BOM independently. Non-major SDK updates are automatically merged only after
the full pull-request verification succeeds; that merge then produces a patch release of the dev server. Other
SDK releases do not trigger this repository directly.

### Release Repository Setup

The GitHub repository must be public. `OSSRH_SIGNING_KEY` and `OSSRH_SIGNING_PASSPHRASE`
are required for signing Packages releases. The Dependabot secret store must contain
`DEPENDABOT_AUTOMERGE_APP_CLIENT_ID` and `DEPENDABOT_AUTOMERGE_APP_PRIVATE_KEY`; that GitHub App needs write
access to contents and pull requests in this repository.

Packages uploads use `https://packages.fluxzero.io/publish/maven`; public downloads use
`https://packages.fluxzero.io/maven`. The publishing job uses the existing organization-wide GitHub OIDC trust,
with audience `https://packages.fluxzero.io/publish/maven` and `id-token: write`. Maven server `fluxzero` receives the
short-lived token as its password. No additional long-lived upload credentials are required.

- `./mvnw -Psign deploy` publishes signed artifacts, sources and Javadoc to Packages.
- `bash .github/scripts/verify-packages-consumer.sh <version>` independently downloads and runs a release.

The existing GPG secrets sign Packages publications. Releases are immutable: after a partial publication, recover
using the original files or publish a new semantic version. Do not rerun a completed Packages upload with rebuilt
JARs or regenerated signatures, and never overwrite published release bytes.

Project-level configuration belongs in `.fluxzero/dev.yaml`. Ephemeral session state, diagnostics, test impact
data, and combined logs are written below `.fluxzero/dev/` in the application project and should not be committed.
Print the configuration reference for the current dev-server version with:

```shell
fz dev config
```

Projects with several complete local setups can define `profiles`, select a `defaultProfile`, and override it with
`fz dev --profile <name>` or `FLUXZERO_DEV_PROFILE`. Existing top-level configuration remains supported. Profile
configuration is deliberately complete rather than inherited, so selecting another profile cannot accidentally retain
applications, secrets, commands, or frontend settings from the default profile.

The output is valid YAML and documents application selection, named application flavors, managed or external
support services and frontends, backend pass-through paths, 1Password secret references, ordered startup commands,
and lifecycle timeouts. `port` is the one public port for the complete dev environment. A managed frontend receives
a separate private `{frontendPort}` in its command. Existing `frontend` configuration continues to serve one UI at
`/`. Use the additive `frontends` map when one environment needs several UIs: each entry has a stable id and optional public mount `path`,
the root frontend omits `path`, and the gateway uses the longest matching path for HTTP and WebSocket traffic.
Set `readinessPath` on a frontend when its functional root redirects or is unsuitable as a health probe; it defaults
to `/`, and readiness probes never follow redirects.
Files changed inside a managed frontend while another dev pipeline is publishing are treated as one coherent update.
The frontend remains available but reports `degraded` until publication settles, then restarts once and returns to
`running` only after its configured HTTP readiness is healthy again. This handoff is based on file ownership, process
lifecycle, and readiness; it does not depend on a frontend framework, generator, or console message format.
Profile-level `backendPaths` add pass-through routes to the built-in `/api` route and keep priority over frontends.
Legacy `gatewayPort`, `{port}`, and frontend-local `backendPaths` remain accepted for version 1 configuration.

Set `frontendOnly: true` on a profile that should run the managed frontend and public gateway without a local
Fluxzero Test Server, proxy, identity provider, applications, compilation, tests, or startup commands. In this mode all
public HTTP and WebSocket traffic, including `/api` and `/_fluxzero`, is routed to the frontend so its own development
proxy can target a remote backend. Backend application settings and `backendPaths` are rejected to prevent a profile
from appearing to start components that it deliberately skips.

Use `projects` inside a profile when one local environment spans independent Maven or Gradle roots. Every named
project has its own directory, application selection, optional application configuration, compile pipeline, source
watcher, rolling replacement, and background tests. The projects share one Fluxzero Test Server and gateway, while an
application configuration can override its namespace. A failed compile or startup in one project leaves the last
ready applications from all projects running. `projects` is additive configuration: existing single-project files
continue to use `apps` and `applicationConfig` unchanged.

Define startup data with profile-level `commands`. Entries run in declaration order across all applications and may
mix existing TestFixture JSON resources with named inline commands:

```yaml
commandDefaults:
  userMetadataKey: $user
  systemUser: $system
commands:
  - src/test/resources/users/*.json
  - src/test/resources/items/create-product.json:
      user: admin
  - create-extra-admin:
      user:
        name: Legacy Admin
      type: com.example.CreateUser
      payload:
        name: Local Admin
```

Referenced JSON resources support TestFixture's `@class`, `@revision`, and recursive `@extends` properties. A short
`@class` value such as `CreateAccount` resolves through the application's generated type registry when the type is
covered by `@RegisterType`; fully qualified class names remain supported. Files may also use the dev server's existing
`type`/`revision`/`payload`/`metadata` envelope. Successful commands run once per
in-memory Test Server; changed or failed commands are retried without re-running unchanged successful predecessors. The
conventional `src/test/resources/fluxzero/dev/commands/**/*.json` directory remains supported and runs after explicitly
configured commands in normalized path order.

The local Test Server starts consumers without a stored position ten seconds before the current end of their log,
instead of the regular one-second look-back. Startup commands published shortly before a new application consumer is
registered therefore remain visible during a normal cold start. Existing stored consumer positions are unaffected and
the mechanism has no dependency on an application framework or framework lifecycle. Command results use the regular
one-minute gateway timeout.

For externally started applications (including `--no-compile-on-start --no-watch`), wait until their
command handlers are connected, then explicitly run the configured startup commands through the local console:

```sh
# consoleOrigin is gateway.metadata.consoleOrigin, falling back to gateway.url, in .fluxzero/dev/session.json.
consoleOrigin=$(jq -r '.gateway.metadata.consoleOrigin // .gateway.url' .fluxzero/dev/session.json)
curl --fail -X POST "$consoleOrigin/_fluxzero/dev/actions/run-startup-commands" \
  -H "Origin: $consoleOrigin" -H 'X-Fluxzero-Console: 1'
curl --fail "$consoleOrigin/_fluxzero/dev/status.json"
```

HTTP 202 means accepted, not completed. Poll `maintenance.busy` until false; require an empty
`maintenance.error` and `startup.state` equal to `succeeded` (or `idle` when no commands are configured).
A concurrent maintenance operation returns HTTP 409. A missing handler fails after the normal one-minute
command-result timeout; the explicit operation has an overall five-minute limit. A timeout cannot undo a
command already delivered to an application. The operation reloads command definitions and uses the existing
session/hash ledger: unchanged successes are skipped and changed or failed entries can run again. It does not
compile, restart, or reset Test Server data, and requires no reset capability from the selected SDK.
Before any run, configured commands appear as `pending`, distinct from an empty command list. Externally started
applications should use fully qualified command types because their build type registries are not managed here.
Use the loopback console origin, including when a separate public ingress serves the application; the endpoint
requires the same local origin and console header as other control actions. Diagnostics contain command identity
and outcome, not payloads or handler exception text.

Every startup command receives `$user: "$system"` metadata by default. `commandDefaults.userMetadataKey` changes the
profile-wide key and `commandDefaults.systemUser` may be either an id or a complete JSON/YAML user object. A command or
file reference can override the identity with `user`; ids use the SDK's user-id metadata support, while complete user
objects remain suitable for applications using compatibility defaults. Ordinary `metadata` is merged on inline and
referenced commands and remains the escape hatch for a command that uses a different user key. Explicit command
metadata wins over defaults; `user` wins over metadata at `userMetadataKey` when both are present. Changing identity
metadata changes the command hash so the command runs again.

```yaml
commands:
  - create-as-sender:
      metadata:
        $sender: admin
      type: com.example.CreateUser
      payload:
        name: Local Admin
```

User ids, including `$system`, require Fluxzero SDK 1.236.0 or newer with defaults version `2026.08.04` or newer, or
`fluxzero.auth.useUserIdMetadata=true`. Configure a complete `systemUser` and complete command `user` objects when an
older application must deserialize user metadata directly.

File entries may use `*`, `?`, and recursive `**` glob patterns. Matches are inserted alphabetically by normalized
project-relative path at the pattern's position in the command list. A pattern without matches is reported as a
configuration error and remains watched, so adding its first matching file recovers automatically.

Use `services` for databases, emulators, log stores, or other local dependencies. A service with `command` is owned
by the dev server; a service with only `url` is external and is never stopped. Named ports accept a fixed number or
`dynamic`. Service-local fields reference a named allocated port as `{servicePort.<name>}`. The resolved URL and ports
are available to application and frontend configuration as
`{services.<id>.url}` and `{services.<id>.ports.<name>}`. HTTP, TCP or explicit log readiness participates in startup,
while service health, process identity, logs, diagnostics, stale cleanup, and bounded shutdown remain part of the
same session.

A service may instead declare `container` to let Dev Server own the container lifecycle:

```yaml
services:
  web:
    container:
      image: registry.example/team/web@sha256:<64-hex-digest>
      runtime: docker                 # or podman / a compatible CLI executable
      pull: always                    # always (alias: verify), if-missing, never
      ports: {http: 8080}              # container-side TCP ports
      mounts:
        - {source: ./local/web.conf, target: /etc/app/web.conf, readOnly: true}
      hostGateway: host-gateway       # explicit gateway IP may be used where required
      # network: existing-network     # optional; otherwise Dev Server owns a session network
      # user: "1000:1000"
      # readOnly: true
      # capDrop: [ALL]
      # securityOpt: [no-new-privileges]
      # command: [server, --port, "8080"]
    ports: {http: dynamic}            # host-side ports; names must match container.ports
    url: http://127.0.0.1:{servicePort.http}
    readiness: {http: "{url}/health", timeout: 2m}
    env: {APP_MODE: development}
    # setupCommand and stopCommand remain available for small project-owned hooks.
```

`container.image` must include an immutable SHA-256 digest; mutable tags are rejected. `container` and the
host-shell `command` are mutually exclusive. Preparation (runtime check, image pull and container creation)
is bounded by `readiness.timeout`, followed by the normal bounded readiness checks. Ports are always published
on `127.0.0.1`. Bind-mount sources are resolved relative to the service directory and must already exist;
`setupCommand` may create them before the container starts. Service environment values are passed through the
runtime process environment, not embedded in command arguments or the ownership journal.

The adapter uses the Docker-compatible `info`, `image inspect`, `pull`, `container create/start/stop/ls/rm`,
`network create/inspect/ls/rm` and manifest commands. `driver` defaults to `podman` for an executable named
`podman`, otherwise `docker`; set it explicitly when using a wrapper. Registry verification performs a fresh
remote manifest lookup independently of the local image cache. Docker uses a temporary local manifest transaction
(never pushed); Podman refuses to treat an existing local manifest list as registry verification. `registryInsecure`
is off by default; explicitly setting it allows HTTP/self-signed registry access for manifest checks (and Podman
pulls). Docker daemon pulls still follow the daemon's own registry policy. Docker and Podman provide this interface; an alternative runtime or
wrapper must implement the same flags. Registry credentials remain in the runtime's existing credential store
or helper. Dev Server does not perform login or accept registry passwords in its configuration, and suppresses
raw registry/creation output from logs and diagnostics. See the [Docker run reference](https://docs.docker.com/reference/cli/docker/container/run/)
and [Podman run reference](https://docs.podman.io/en/latest/markdown/podman-run.1.html) for runtime-specific network semantics.

With `always`/`verify` (the default), both remote manifest verification and the pull must succeed even with a warm cache. `if-missing` checks the registry
only when the pinned reference is absent; `never` requires it in the cache. Service metadata separately reports
`container.cachedBeforePull`, `container.registryAccess` (`not-checked`, `verified`, `failed`), image ID, requested
digest, phase and failure category. A warm cache alone never means registry access was verified.

Containers in the same session and runtime share an owned network and can resolve each other by service id.
The neutral host alias `fluxzero.host.internal` maps to `container.hostGateway` (default `host-gateway`); the host
service must bind to a reachable interface. For an ingress container, `gateway.host: fluxzero.host.internal`
and an appropriate explicit `gateway.bindAddress` use the same alias. Podman VM/rootless or other network setups
may require an explicit host gateway IP. An explicitly named existing network is used but never removed.

Attached runtime output feeds the existing service log/readiness handling and `output.redact` rules. Exiting
containers fail the service; restarting the environment recreates them. Session/project labels and an atomic
`.fluxzero/dev/containers.json` ownership journal precede resource creation. Normal shutdown first gives containers a bounded graceful stop, then removes owned
containers and their shared network after the last service; the next Dev Server start reconciles interrupted
sessions before launching replacements. Cleanup never removes resources without matching ownership labels and
fails visibly if the runtime is unavailable. Keep the journal when recovering an interrupted session; it contains
resource names and runtime paths, not credentials or environment values. Existing command-backed and external
services continue to work without container tooling.

The opt-in `ContainerServicesE2EIT` qualification requires Docker and can be run with
`./mvnw -B -Dtest=ContainerServicesE2EIT -Dfluxzero.dev.containerE2e=true test`. It exercises a private local registry
with isolated fixture credentials, cache/pull policies, real readiness and interrupted-session cleanup.

A managed service can own the public application origin. Select it with `publicIngress` (also supported inside
named profiles); its `url` must resolve to an HTTP(S) origin without a path, query, fragment or credentials:

```yaml
publicIngress: edge
services:
  edge:
    setupCommand: ./local/render-ingress-config {gateway.url}
    command: ./local/run-ingress --port {servicePort.http}
    stopCommand: ./local/stop-ingress
    ports:
      http: dynamic
    url: "http://localhost:{servicePort.http}"
    readiness:
      http: "{url}/health"
```

The example commands are project-owned adapters for your ingress. `{gateway.host}`, `{gateway.port}` and
`{gateway.url}` identify the internal application gateway; its socket is reserved before any service starts.
They are available in service setup/start/stop commands, environment and readiness fields, and application/frontend
configuration. A service `setupCommand` runs before `command`, with the same working directory, environment,
redaction and process ownership, bounded by `readiness.timeout`. Setup output does not satisfy log readiness.
Ingress startup runs concurrently with applications/frontends, so a readiness check may depend on them without
blocking their startup. Ingress failures appear through ordinary service status, logs and diagnostics.

With ingress enabled, App preview, application links, IDP issuer and callback configuration use the ingress origin.
Devboard has a separate loopback listener, recorded as `gateway.metadata.consoleOrigin` in the session; `port`
configures that listener. Devboard routes are unavailable through the internal application gateway. Direct
application requests on the console origin redirect to the ingress. Workspace restarts retain the console port.
The preview keeps frontend selection, refresh and its explicit Back/Forward history on the public origin. Browser
same-origin rules prevent Devboard from inspecting subsequent links or SPA navigation inside a cross-origin
iframe; Copy/Open therefore use the last explicitly selected URL in that case.

For a container ingress, configure the host address **as seen by that container**, independently of the interface
on which the internal gateway listens:

```yaml
gateway:
  host: host.containers.internal
  bindAddress: 0.0.0.0
```

These settings are runtime-independent: commands and network configuration remain in the project profile. For
example, Docker Desktop supplies `host.docker.internal`; Podman supplies `host.containers.internal` in supported
network configurations. Neither hostname alone enables access to host loopback on every platform. Choose a
reachable host interface or configure your runtime's loopback forwarding/host networking. Prefer a specific
reachable interface where available; `0.0.0.0` listens on every IPv4 interface. Application and frontend processes
can keep listening on loopback, and Devboard always stays on loopback. No container runtime is detected or
reconfigured automatically. See [Docker networking](https://docs.docker.com/desktop/features/networking/networking-how-tos/)
and [Podman networking options](https://docs.podman.io/en/latest/markdown/podman-run.1.html).
Without `publicIngress`, the existing single loopback origin remains unchanged.

Services without a local HTTP/TCP endpoint can opt into startup readiness from process output:

```yaml
services:
  stripe-webhooks:
    command: >-
      stripe listen --skip-update --color off
      --config .fluxzero/stripe/config.toml
      --forward-to http://localhost:4242/api/checkout/webhook
    readiness:
      log: 'Ready!'
      timeout: 30s
    output:
      redact:
        - 'whsec_[A-Za-z0-9]+'
```

`readiness.log` is a Java regular expression searched on each stdout and stderr line after ANSI formatting is
removed. It requires a managed service with `command` and is mutually exclusive with `readiness.http` and
`readiness.tcp`. With no explicit readiness variant, `url` still supplies HTTP readiness. The startup timeout
defaults to two minutes. The matcher is installed before process launch, so immediate output is recognized.
Timeout or exit before readiness fails startup; exit afterwards makes the service unavailable. A log match is a
one-time startup signal: it does not establish continuing connectivity to a remote provider.

`output.redact` is an ordered list of Java regular expressions. Matches become `[REDACTED]` before output reaches
the terminal, stored logs, diagnostics, or MCP, including output from `stopCommand`. When redaction is configured,
ANSI formatting is removed before replacement so styling cannot split a sensitive value. Readiness matches the
original ANSI-free line inside the process adapter; that unredacted line is neither retained nor published.
Patterns are compiled once before launch; invalid or blank patterns reject configuration. They are literal regexes,
without placeholder expansion. Matching is line-based and does not retain an output history. Configure patterns
for the sensitive values the command emits. Frontend readiness is unchanged.

See [`docs/developer/composed-environment-contract.md`](docs/developer/composed-environment-contract.md) for a full
Dashboard/Auditlog example that combines named profiles, independent build projects, multiple frontends, and
namespace overrides.

Environments stop after 24 hours without source, browser, build, test, command, or attach activity by default,
including before initial readiness. Configure `lifecycle.idleTimeout` with values such as `30m`, `24h`, or
`disabled`; the limit applies in attached and detached mode.

## Development Principles

- A newly compiled application becomes active before the previous ready instance is stopped.
- Compile, application replacement, frontend lifecycle, and background tests remain independent pipelines.
- Failed compiles, failed application starts, and failed tests do not take the last working application down.
- Frontend integrations are command- and protocol-based rather than tied to a specific framework.
- Secret references may be shared in project configuration, but resolved secret values are never persisted or
  included in diagnostics.

See [`docs/developer/dev-server-implementation-plan.md`](docs/developer/dev-server-implementation-plan.md) for
the implemented architecture, phases, and verification scenarios.

## Related Repositories

- [Fluxzero Java SDK](https://github.com/fluxzero-io/fluxzero-sdk-java)
- [Fluxzero CLI](https://github.com/fluxzero-io/fluxzero-cli)

## License

Fluxzero Dev Server is available under the [Apache License 2.0](LICENSE).

## Development console

Open the printed **Dev console** URL (`/_fluxzero/dev/`). Without public ingress this shares the application origin. App preview opens by default. The **Dev environment** page and **Monitoring** menu show only the
selected dev server. Use the sidebar dropdown to switch servers: results are grouped as **Current**, **Running**
and **Stopped**. Search by name or folder. Selecting an active server opens its App preview; selecting an inactive server with an existing folder offers to start it in the background. Startup uses
that project's `.fluxzero/dev.yaml` and the current dev-server distribution, without restoring temporary
command-line overrides from earlier launches. The browser switches after the server's console is ready.

Use the pencil next to the server title on the Dev environment page to distinguish folders with the same name. The
default is the folder name; **Use folder name** restores it. These local display names are stored in
`~/.fluxzero/dev/environments/names/`
and survive server restarts. They do not rename project directories or applications. Inactive servers can be
removed using the trash button in the dialog shown when selecting them, without deleting project files.

Auditlog is enabled by default for local backend environments. Its backend and UI are bundled with the Dev Server;
no separate checkout or user configuration is required. A project's `monitoring: {enabled: false}` opts out.
Optional `~/.fluxzero/dev/monitoring.yaml` settings customize machine defaults; project settings override them.
See [local monitoring](docs/local-monitoring.md) for Auditlog setup, native VictoriaLogs, the testserver adapter
and resource limits.

Monitoring uses the dashboard's section navigation and page layout. The current view title and project name
sit above the embedded page, sharing its background and content gutters in light and dark themes.
The embedded application keeps its existing filters, trace navigation and per-view state when switching screens.

The **Dev profile** selector below the server picker lists the named profiles from `.fluxzero/dev.yaml`.
Switching requires confirmation because it restarts the entire environment, resets in-memory application data,
and reruns startup commands. The standalone server validates the selected configuration before stopping the
current environment, preserves the public port and explicit launch options, and reconnects the dashboard.
The selection survives subsequent dashboard restarts within the running launcher; it does not change
`defaultProfile` or persist after stopping the launcher. A fresh launch uses the normal CLI/configuration selection.
Embedded previews without restart support display the active profile without allowing a switch.

### Component resources and maintenance

Dev environment shows one compact card per backend application, with memory, status and an individual restart
beside its status badge. Customer applications have no storage metric. A separate **Dev resources**
section reports combined usage of the dev server, Test Server and Proxy, managed UI servers, monitoring
and supporting services. Monitoring storage is reported only there. Tests are workspace-wide and have their own sidebar page.
A stopped application stays visible. Infrastructure status and memory offer hover/focus breakdowns by component.
Graph buttons open dialogs with a time axis and byte scale for memory and monitoring storage.
Memory shows used / maximum: Java components report actual heap usage and the effective JVM heap limit;
VictoriaLogs reports Go-managed memory (Sys minus HeapReleased) and its exported Go memory limit. The dev server
reads its own heap directly and samples managed Java processes through local JMX. Attach and sampling run in a
bounded background pool. Components without a managed heap measurement or limit (such as Node frontends, Mailpit
and webhook forwarders) use measured process-tree RSS on Unix or working set on Windows. The infrastructure total
adds these displayed measurements; an unknown limit remains unknown and is omitted from the usage label. If a
heap limit is known but its usage is unavailable, RSS is not substituted against that limit. Missing process
measurements also remain unknown.
The memory breakdown provides a graph button per service, opening a dialog with the component's history.
The dev server retains at most 60 five-second samples in memory, including usage and limits per component ID,
even with no browsers connected. Missing samples leave gaps. Navigation, reload and reconnect restore the same
history; restarting the dev server starts a new history. Monitoring storage shows its on-disk size
and configured retention threshold. Its chart scales to that threshold (1 GiB by default), retained with each sample,
rather than the observed storage peak. Totals, limits and component details automatically use IEC units (B, KiB,
MiB, GiB and larger). Cards show labeled memory and storage measurements and reflow into a single column on
narrow screens. Long names and paths wrap, and component popovers stay within the visible viewport.

The workspace restart control offers **Apps** and **All**. The selected scope is remembered in localStorage; the initial default is Apps.
Choosing a scope does not execute the action. Apps reuses the last ready backend builds and replaces
managed frontend processes while retaining their ports and the Test Server. Each app also has an individual restart.
All replaces the managed environment within the standalone launcher JVM, retaining the public
port. It always asks for confirmation and warns that in-memory application data is reset because a fresh Test Server
is started. Configured initial commands run again; on-disk VictoriaLogs monitoring history is deleted after stopping its writers.
Profile switches and ordinary stop/start preserve this history. A failed storage reset is reported without restarting.
The five-minute resource graph history and process-local counters start fresh. With `monitoring.storage: testserver`,
monitoring data is in-memory and resets too. The launcher PID stays unchanged.
There is no separate Reset data action in the dashboard. Legacy per-store HTTP maintenance actions remain for
compatibility. All maintenance actions require a same-origin loopback POST.

The test bar includes left-aligned passed / failed / total counts using the table status colors. Total represents the
known project inventory, independent of the run selection. A selective run temporarily clears the previous outcomes
of its selected tests, preserving other results, then updates each outcome live. Errors count as failures; skipped
and pending tests remain neutral. Unknown inventories display `?` instead of substituting the number executed.
The bounded inventory and latest outcomes are stored in `.fluxzero/dev/test-inventory.json` and survive reconnects
and dev-server restarts. Missing results and interrupted tests never become synthetic passes.

### Console preferences

The theme icon beside the connection status opens a vertical menu for Light, Dark and System.
It shows the current preference (System follows operating-system appearance changes), and the selected option
is highlighted. Theme preferences are saved in browser local storage for the current dev-server address.

Environment restart always opens a confirmation dialog. Cancel or Escape dismisses it without restarting.
Confirmation cannot be disabled, including by preferences saved in earlier versions. Old Settings links redirect to Projects.

### Fast compilation and test consistency

For Maven reactors, each application uses Maven's resolved runtime classpath to select
which local module outputs enter its immutable build snapshot. Test-only modules and
excluded dependencies stay outside ordinary applications; explicitly selected test
applications use the resolved test classpath. Resolved local main and test output
directories are copied into the snapshot, including canonicalized workspace paths.
Resolved JARs retain their exact identity; they are never replaced based on their filenames.
Dependency management, profiles and transitive selection remain Maven's responsibility; the server
does not reconstruct a dependency graph from POM declarations.

Opt-in `fastCompiler` Java reloads compile the complete main source set using Maven-derived
metadata. They share the build coordinator with Maven compilation and tests: an older running test
build is interrupted before the fast compile starts. A successful fast compile also updates Maven's
ordinary class and generated-source outputs while holding that lock, so the next test lifecycle
sees the current bytecode even when an earlier compiler finished writing an old class after a save.
Running applications retain their immutable build snapshots. Failed fast compilation still uses
the existing Maven fallback; partial fast output is never copied into the test classpath.

### Live test progress and output

**Tests** has its own sidebar page. Named scenarios and their latest outcomes appear in one card.
Compact **Rerun** and **Pause** / **Resume** actions remain available above the tabs.
Technical logs are available in the **Output** tab on the right. The default **All** filter shows every discovered test,
with failed tests first. Use **Passed**, **Failed**, or **Skipped** to narrow the results. Search works across
names, suites and modules, with 50 results per page. This inventory is
loaded only while viewing Tests, separately from the frequent status updates. It describes discovered tests,
not a claim that every possible application scenario is covered.

JUnit display names (including dynamic/parameterized invocation names) are retained across restarts. Older
inventories and Gradle results use readable names derived from test identities. Without named telemetry,
the aggregate run results and output remain available; individual outcomes are never inferred from counts.

The dev server automatically adds a small listener to Maven/JUnit Platform test runs and callbacks to Gradle
`Test` tasks. Customer source files and build configuration do not need changes. Each completed invocation
updates the test bar through the console WebSocket, including parameterized, dynamic and forked tests.
JUnit Platform discovers the test classes in the runner's test output directory without executing unselected tests.
Parameterized and dynamic invocations can change the inventory during execution. Gradle learns the inventory from
completed full runs and uses stable testcase identities during selective runs. Newly discovered cases start pending;
removed cases are pruned when a fresh inventory or a completed full run establishes their absence.
When events are unavailable, XML remains the fallback for run diagnostics; incomplete telemetry does not invent
per-test outcomes. An interrupted run keeps its valid reported outcomes and leaves unfinished tests pending.
If test planning fails before execution, the run is marked incomplete and the output identifies the internal
failure. Pending changes are retained for the next source change, Resume, or Rerun; the server does not keep
retrying an unchanged planning failure. Payloadless requests in test-impact data remain valid and do not
prevent affected or previously failing tests from running.

The rerun button beside the test bar runs the full suite for each test-enabled module, even with unchanged
inputs. Runs use the existing test pipeline. A newer code-change run supersedes a queued manual run;
a manual run interrupted for compilation is not automatically resumed. Gradle manual runs use
`--rerun-tasks` to bypass up-to-date checks and cached task results. Output is always visible at a default and minimum height of 80 pixels; drag the lower-right corner to resize
it vertically. The pause/play button pauses only automatic tests; builds and UI servers continue running,
and manual reruns remain available. Output follows new lines when already at the bottom and preserves the
viewport when scrolled up. Hovering or focusing the output reveals scroll-to-bottom and clear buttons.
The clear button clears the shared
output history, including on reconnect, while keeping test results and application data. The dev server retains the latest 200 lines, limited to 2,000 characters each,
in memory and restores this tail on reconnect. Output is escaped as text and terminal colors are stripped.

The listener uses an authenticated, run-scoped loopback connection, bounded queues and a Java 8 compatible
helper JAR; it does not package another JUnit runtime into the customer application. Gradle callbacks disable
configuration caching for that test invocation, but leave up-to-date checks and the test result cache intact.
Telemetry is best-effort and cannot change a test result. The build command's exit status and fresh test
reports remain authoritative for completion, including failures outside individual test methods.

### Console push protocol

`/_fluxzero/dev/updates` is a local, same-origin WebSocket endpoint (protocol version 1). Like Dashboard, the
UI publishes incoming updates to its DOM handlers; commands and queries remain HTTP requests behind their
existing DOM handlers. Opening a connection returns `{type: "snapshot", version, sequence, status, environments}`;
`status.resourceHistory` contains the bounded resource history. Subsequent `{type: "update", ...}` frames carry
only changed top-level status fields, an optional changed environments list, and an optional new `sample`.
Test output uses `output: {firstSequence, lines}` with only newly appended lines; clients evict older lines
using `firstSequence`; zero clears the output. Snapshots include the complete retained `status.testOutput` tail.
Status objects within a changed field are replacements, not recursive patches. Heartbeats carry the current
sequence. Reconnect always returns a fresh snapshot; clients replace old state and reconnect on sequence gaps.

Sampling is shared across all clients and continues without a browser. Test run state transitions request an
coalesced refresh within 100 ms; OS memory is sampled at most every five seconds. The UI no longer polls status or environments.
The server accepts at most 32 sockets and disconnects stalled clients with bounded outgoing queues (16 frames,
1 MiB of text) and a ten-second send deadline. The UI detects silent connections within 30 seconds and retries
with exponential backoff up to 30 seconds. The channel accepts no commands; lifecycle actions retain the
same-origin HTTP protections and flush their acceptance before a gateway restart.


---

<p align="center"><strong>Are you a builder or coding agent?</strong><br>We welcome your ideas, issues, and pull requests!</p>

<p align="center">
  <a href="https://github.com/fluxzero-io/fluxzero-sdk-java"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/sdk-light.svg" alt="SDK — Connect your code to Fluxzero"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-agent-plugins"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/agents-light.svg" alt="Agent plugins — Guide your coding agent"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-cli"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/cli-light.svg" alt="CLI — Create, run, and deploy apps"></picture></a>
  <a href="https://github.com/fluxzero-io/fluxzero-dev-server"><picture><source media="(max-width: 520px) and (prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-mobile-dark.svg"><source media="(max-width: 520px)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-mobile-light.svg"><source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-dark.svg"><img src="https://raw.githubusercontent.com/fluxzero-io/.github/21a1ad90e2cd306a35b6f7f9f969f500e99dd70a/assets/brand/2026-09/profile/dev-server-light.svg" alt="Dev Server — Develop and test locally"></picture></a>
</p>

<p align="center">
  <a href="https://fluxzero.io/">Website</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/how-it-works">How it works</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/docs">Docs</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/about">About us</a> &nbsp;·&nbsp;
  <a href="https://fluxzero.io/contact">Contact us</a>
</p>

### Stop and start from the dashboard

The workspace page offers **Stop** with two scopes. **Workspace** is the default: it stops managed apps, frontends, builds, tests and supporting services, while retaining the dashboard controls and workspace ownership. Choose **Start** (a single action without a dropdown) to initialize the workspace again on the same URL and with its current profile. In-memory application data is lost; monitoring history stored on disk is retained.

**Everything** also closes the dashboard and exits the dev server. Start again with `fz dev` in the workspace, or through another running workspace’s dashboard. Both stop actions require confirmation. The complete shutdown scope is never saved as a default.

A workspace whose dashboard remains available has session status `idle`; its gateway and heartbeat remain active, and its application, Test Server, MCP and supporting services are stopped. `fz dev` resumes it and `fz dev stop` closes it completely.

### Agent workflow guidance

MCP `get_workflow` returns versioned guidance for `setup`, `development`, `preview`, `monitoring`,
`progress` and `startup` (`overview` lists the topics). The installed agent plugin keeps stable routing
and safety agreements; evolving workflows are shipped with the dev server. The stdio bridge forwards
this tool to the selected running project's server. Before startup it can provide the bridge's bundled
instructions, explicitly labelled as such; agents should read again after starting or selecting a project.
An older pinned server without this tool returns an explicit unavailable response: agents use its advertised
tools and configuration reference, without upgrading the project implicitly.

### Updating from Devboard

When launched by an update-aware CLI, Devboard checks for a newer stable,
compatible dev-server release shortly after startup and then hourly. The quiet **Update & restart** action
appears above the sidebar connection indicator only when an update is available. Offline checks and older
CLI installations leave the workspace usable and do not show an issue. Snapshot builds are excluded.
An explicit version pin does not hide available updates: the confirmation explains that a manual update
changes this session only. Explicit version settings are preserved and may select the pinned version again
on a future start.

The dev server delegates version selection and checksum-verified artifact preparation to `fz dev check-update`
and `fz dev prepare-update`. It downloads before stopping anything and revalidates the selected version.
Confirmation resets local in-memory application data and monitoring history, reruns startup commands, and
preserves source files and `.fluxzero/progress.yaml`. The replacement uses the same URL and selected profile.
If the replacement cannot start its control plane, the previous distribution is restarted; cleared data is
not restored. Application build failures remain visible in the new server for diagnosis.

This requires both the updated CLI and dev server. Restart an existing session through the updated CLI to
enable checks. The action updates only the selected workspace's server, never the CLI or agent plugins.

### Managing projects in Devboard

Choose **Manage projects…** in the Project selector to open an existing local project,
create a project, start or stop another project, rename its display label, or remove stopped projects from the list.
Starting a project keeps the manager open; **Open** navigates to its Devboard.
For the current project, **Workspace…** opens its existing stop controls.
Removal only changes the local registry; project files are kept. Missing folders can
be removed together. Running projects must be stopped before removing their entry.

**New project** takes a name and a parent folder. Devboard invokes the installed
`fz init` with the standard Java/Maven template and initializes Git in a new child
folder. Existing folders are never overwritten. If scaffolding fails, any generated
files remain available for inspection. After scaffolding, the project opens in its
own Devboard. **Open existing** accepts Maven, Gradle or `.fluxzero/dev.yaml` projects.
The folder browser lists local directories only and accepts manually entered paths,
including hidden folders. Click a breadcrumb to navigate to a parent folder; long
paths collapse their middle folders into an expandable ellipsis. These actions
require the same-origin local console.

## Managed local BFF authentication

With the default `idp: managed`, applications carrying `io.fluxzero.idp:client-bff` use the managed test IDP.
The dev server supplies the issuer, public origin, and application ID as client ID; the library derives its
`/auth/<applicationId>/login` callback. Route `/auth` (or the configured auth path) to the backend when using a
frontend development server. No application-specific test IDP or session-key generator is needed.

The dev server creates a random AES-256 session key per project and application under ignored
`.fluxzero/dev/oidc/<stable-id>/session.jwks`, with owner-only file permissions on POSIX. It injects only the path as
`fluxzero.auth.session-key-file`. Reloads and dev-server restarts reuse that file; deleting the directory invalidates
existing local sessions. This is local development material, never production key provisioning.

Before calling the application main method, a small bootstrap uses the application's own SDK property source to
check for an existing `fluxzero.auth.session-key-file` or `fluxzero.auth.oidc.disabled=true`. Environment variables,
system properties, additional Fluxzero configuration locations, and `application[-<environment>].properties` keep
their normal precedence. An explicit key path is left untouched; opt-out skips managed key creation. The bootstrap
adds no SDK dependencies or configuration resources to the application classpath. Configuration created later by
application code should select its own key explicitly, or set the opt-out in one of these startup sources.
`idp: external` leaves authentication configuration to the application. Consumers without `client-bff` retain their
existing defaults.
The bundled test IDP supports authorization code with PKCE and nonce using client authentication `none`.
It issues client-bound rotating refresh tokens, preserves the login session ID and nonce, and rejects refresh after
provider logout. State remains in memory and is reset when the managed IDP restarts.

Managed IDP routes under `/_fluxzero` use the dedicated local
`fluxzero-managed-idp` namespace, so application handlers such as MCP discovery
cannot compete for the same paths. Application routes and external-IDP mode retain
their own routing. The stub derives its public redirects and cookie paths directly
from the supplied issuer, including `/_fluxzero`; the dev server does not rewrite
these IDP redirects. The local stub covers public-client PKCE, not production
private-key client policy, account management or backchannel delivery.

## Test Server environment

Configure environment overrides for the managed SDK Test Server and its embedded proxy in `.fluxzero/dev.yaml`:

```yaml
runtime:
  env:
    FLUXZERO_LOG_RETENTION: P2D
```

`runtime.env` accepts arbitrary environment variables and overrides inherited values only for that process.
The Test Server interprets them; for example, `P2D` retains its logs for two days. Application and support-service
`env` settings remain separate. The same block is supported inside a named profile. Values are not printed in
configuration summaries; do not commit credentials. Changes take effect only after an explicit Dev Server restart,
which clears in-memory Test Server data. They do not automatically restart the environment.

Startup and terminal attachment links open Devboard, where App preview opens the application.

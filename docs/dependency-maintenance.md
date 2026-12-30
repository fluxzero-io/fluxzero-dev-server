# Dependency maintenance

Captain Patch tracks the root Maven dependencies, GitHub Actions, Devboard frontend and
framework fixtures configured in `.captainpatch.yml`. Each npm fixture has its own manifest and
lockfile. Fluxzero Maven releases come from `packages.fluxzero.io/maven`.

The managed `io.fluxzero:fluxzero-dev-monitoring` version selects a complete, released
backend and UI. Updating that property regenerates the integrity manifest during the build.
Qualify monitoring updates with the platform matrix and standalone Maven consumer check
before merging. The consumer resolves the exact published bundle and tests log ingestion.

The plain-app and test-events Maven fixtures have their own update directories;
the plain-app SDK version is supplied by the owning E2E test and is excluded from
independent updates there. The test-events Gradle build is maintained separately.
The frozen repair-cafe fixture exercises the historical
Spring Boot/SDK 1 application layout. Preserve that complete compatibility input
rather than migrating a legacy application as an incidental dependency change.

TypeScript stays on 6.0.x because Angular's compiler and builder require
`>=6.0 <6.1`; assess TypeScript 7 when Angular supports it. The console build and
tests use the Maven-installed Node 24 LTS runtime. Review that exact Node patch
with build maintenance; its Maven plugin configuration is not an npm dependency.

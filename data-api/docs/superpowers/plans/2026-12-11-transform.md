# Service B implementation plan

**Goal** — Serve the supplied transform contract on port 8081.

**Architecture** — An early servlet filter checks the single shared header before Spring MVC reads JSON. The controller checks the JSON node type before converting text with `Locale.ROOT`.

**Stack** — Java 21, Spring Boot Web 3.5.16, Maven, embedded Tomcat and JUnit.

**Scope** — Execute the supplied Service B brief directly in `data-api/`. Keep test values synthetic and out of logs. Leave shared tooling, integration and Docker execution to the coordinator.

## Review focus

Cover repeated identical headers, malformed JSON with invalid credentials, whitespace-only configuration, JSON scalar coercion and Unicode case expansion.

## 1. Require a single internal token

- [x] Create `pom.xml`, the `DataApiApplication` bootstrap and `application.properties` with port 8081. Use package `com.winwin.dataapi` in both Java source trees.
- [x] Write `StartupTest` and `TransformHttpTest`. Expect startup failure for missing and blank configuration. Expect 403 for absent, incorrect and repeated headers on valid and malformed bodies. Run Maven `test` and confirm these fail without the filter.
- [x] Add `InternalTokenFilter` with startup validation and header enumeration. Rerun `test` and expect all checks to pass.

## 2. Transform JSON and package the app

- [x] Extend `TransformHttpTest` to require exactly `{"result":"HELLO"}` on success, Unicode and empty string support, and 400 for invalid bodies. Verify the missing route fails these cases.
- [x] Implement `TransformController` at `POST /api/transform`. Reject absent, null and non-string text and malformed JSON. Run the full suite.
- [x] Add `Dockerfile` and `.dockerignore` for a source build and non-root JRE. Run Maven `verify`, inspect the packaged JAR and review the service against the brief.

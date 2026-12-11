# Service integration implementation plan

> Use Superpowers execution and verification skills for each task.

**Goal** — Run two small Spring Boot apps and PostgreSQL with a single Compose command.

**Architecture** — The client registers, logs in and posts text to auth-api.
Only auth-api accesses the database. It calls data-api over the Compose
network with the shared header and logs successful responses.

**Tech stack** — Java 21, Spring Boot 3.5.16, Maven, PostgreSQL 16 and Docker Compose.

**Spec** — The user's two-service brief. The two requested service chats own
their respective Maven projects, Dockerfiles and isolated tests. The
coordinator owns integration, configuration and the README.

## Global constraints

- Keep secrets out of source and logs. Use an isolated database for checks.
- Use UUIDs, BCrypt, bearer JWTs, and uppercase text with Locale.ROOT.
- Bind only the two HTTP ports to localhost. Keep Postgres on the private network.

## Review focus

Check missing secrets, inconsistent service addresses, untrusted calls to
data-api, untrusted calls to auth-api, and missing or incorrectly linked log rows.

## 1. Service contracts

- [x] In `auth-api/`, test registration (201), login (200), invalid credentials
  and protected access (401), a successful call to B, and persistence after success.
- [x] In `data-api/`, test `POST /api/transform` with an invalid or missing
  `X-Internal-Token` (403), malformed inputs (400 with a valid token), and
  `{"text":"hello"}` returning `{"result":"HELLO"}`.
- [x] Run `mvn -f <service>/pom.xml clean verify` for both services.

## 2. Compose and live checks

- [x] Check that the Compose model fails without required secrets. Add
  `docker-compose.yml` and validate the rendered environments, dependencies,
  private database and localhost port bindings using `docker compose config`.
- [x] Document setup and the HTTP flow in `README.md`. Exercise it against a
  new synthetic account, checking 401 and 403 responses as well as the result.
- [x] Query `users` and `processing_log` for the account, its BCrypt hash format,
  one matching input/output pair and a timestamp. Check logs for credential leaks.
- [x] If a Docker engine is unavailable, use the packaged jars and a disposable
  native PostgreSQL cluster, and report container startup as unverified.

## Verification on 2026-12-11

Both clean Maven builds passed, with 11 auth-api tests and 19 data-api tests.
The live checks used PostgreSQL 16.16 and the packaged jars on loopback.
They confirmed the HTTP flow, password hashing, linked log rows, rejection of
U+0000 before persistence and no extra row during a data-api outage.
The Compose model passed validation. Docker Engine was unavailable, so
the images and container health checks were not run.

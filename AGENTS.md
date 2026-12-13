# Project instructions

Use Superpowers for every task in this project. Start with
`superpowers:using-superpowers`, then apply the relevant Superpowers skills
for the task, including verification before claiming completion.

Use synthetic data in isolated tests. Keep secrets, passwords and tokens out
of logs, committed configuration and test reports.

Keep both Spring Boot services small. Introduce an abstraction when it serves a
concrete need in this project.

## Java structure and DTOs

- Use ordinary Java classes throughout both services. Java records are excluded,
  including in tests. Model request and response bodies as named DTO classes
  in `dto` and use Lombok for routine getters, setters and constructors.
- Organize classes by responsibility under each application's base package.
  Put controllers in `controller`, business logic in `service`, filters in
  `filter`, HTTP clients in `client` and Spring wiring in `config`. Keep JPA
  entities, repositories and custom validators in their own packages.
- Keep controllers thin. For example, `TransformController` accepts a
  `TransformRequest`, delegates uppercasing to `TransformService` and returns
  a `TransformResponse`. Bind the request directly to its DTO, avoiding
  manual `JsonNode` parsing.
- Centralize HTTP exception handling in `@RestControllerAdvice`. In data-api,
  `handlers/ApiExceptionHandler` maps unreadable request bodies to HTTP 400.
  Keep `@ExceptionHandler` methods out of controllers.

## Request validation

- Apply `@Valid` to controller request bodies and declare constraints on DTO
  fields. Prefer standard Jakarta annotations such as `@NotNull`, `@NotBlank`,
  `@Email` and `@Size`. Keep validation methods such as `tooLong()` out of DTOs.
- Use `@MaxUtf8Bytes(72)` for BCrypt passwords. `@Size` measures Java string
  length, so a multibyte password can pass a 72-character limit and still
  exceed BCrypt's 72-byte limit.
- For text that auth-api stores in PostgreSQL, use `@NoNullCharacter` to
  reject an embedded U+0000. Implement that check with a direct character
  lookup. A regular expression is unnecessary. Use `@NotNull` separately
  when the field itself is required.
- Require JSON strings for string fields. Configure Jackson in both services
  to reject numbers and booleans supplied for these fields before DTO validation.

## Routes and HTTP clients

- Define endpoint paths as named constants. Use `DataApiPaths` for auth-api
  routes shared by controllers and Spring Security. Keep the transform path
  in a named constant on each side of the service boundary.
- Separate client construction, reusable HTTP operations and service calls.
  `JsonHttpClient` provides GET, POST, PUT and DELETE with a URL, a response
  type and a body where applicable. `DataApiClientConfig` configures the
  data-api base URL, timeouts and internal header. `DataApiClient` owns the
  typed `transform(text)` operation.
- Scope `X-Internal-Token` to the dedicated data-api client and keep redirects
  disabled on that client. Resolve its fixed transform path relative to the
  configured base URL. This keeps credentials off unrelated clients and
  removes the need for an origin allowlist or default-port comparison.

## Authentication and persistence

- Store BCrypt hashes in `users.password_hash` and verify passwords with the
  password encoder. Use `JWT_SECRET` to sign and verify bearer JWTs. Identify
  the caller from the verified token's `sub` claim (the user's UUID). Keep
  authentication stateless and tokens out of the database.
- Read database connection settings from `POSTGRES_URL`, `POSTGRES_USER` and
  `POSTGRES_PASSWORD`. Load both authentication secrets from the environment. Keep
  `JWT_SECRET` separate from `INTERNAL_TOKEN`. The latter authenticates
  auth-api to data-api. Reject a missing or invalid internal header with 403.
- Let auth-api own the PostgreSQL schema through versioned Flyway migrations
  in `auth-api/src/main/resources/db/migration/`. Keep
  `spring.sql.init.mode=never` and `spring.jpa.hibernate.ddl-auto=validate`
  so Flyway applies changes and Hibernate checks the mappings.
- After a successful transform, save the authenticated user's ID, input,
  output and timestamp in `processing_log`.

## Tests, documentation and review

- Use Mockito for unit tests. For changes to the two-service flow, run both
  Maven suites locally and verify it through Docker Compose. Register, log in,
  process text, and query PostgreSQL for the matching user's log row. Check
  that a missing bearer token returns 401 and a missing or invalid internal
  token returns 403.
- Use a fresh set of synthetic data for each independent scenario. Keep the
  same data across steps that verify persistence, and preserve real data.
- Keep README edits focused. Preserve the author's wording and intentional
  deletions, including removed test scripts. Keep the Bash commands for
  inspecting users and processing history usable from outside the repository,
  or state which directory they require.
- When a pull request is submitted for the user's approval, leave it open
  until the user authorizes the merge.

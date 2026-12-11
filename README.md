# WinWin processing API

Register with **auth-api**, log in, then send text to `POST /api/process`.
For `{"text":"hello"}` the response is `{"result":"HELLO"}`.
Each successful request adds a row to PostgreSQL for the authenticated user.

| Service | Address | Role |
| --- | --- | --- |
| auth-api | `http://localhost:8080` | BCrypt passwords, one-hour bearer JWTs, processing and persistence |
| data-api | `http://localhost:8081` | Uppercases strings with Java's `Locale.ROOT` |
| postgres | `postgres:5432` inside Compose | Stores users and processing history in a named volume |

## Run with Docker Compose

Use Docker with Linux containers and Compose v2 or newer. Both Dockerfiles
package the main sources. Run the test suites separately with Maven as shown
below. Run all commands from the project root.

### 1. Set up secrets once

If `.env` already exists, keep it. On a fresh checkout, generate three
independent secrets with one of the following commands.

**PowerShell 7.2+**

```powershell
function New-LocalSecret { [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32)) }
$config = @(
    "POSTGRES_PASSWORD=$(New-LocalSecret)"
    "JWT_SECRET=$(New-LocalSecret)"
    "INTERNAL_TOKEN=$(New-LocalSecret)"
) -join "`n"
New-Item -Path .env -ItemType File -Value $config -ErrorAction Stop | Out-Null
```

**Bash with OpenSSL**

```bash
(
  set -euC
  umask 077
  for key in POSTGRES_PASSWORD JWT_SECRET INTERNAL_TOKEN; do
    secret=$(openssl rand -hex 32)
    printf '%s=%s\n' "$key" "$secret"
  done > .env
)
```

Alternatively, copy `.env.example` to `.env` and fill in the empty values.
Use at least 32 random bytes for `JWT_SECRET` and a nonblank, header-safe
`INTERNAL_TOKEN`. Keep `.env` private. Compose defaults to `POSTGRES_USER=winwin`
and `POSTGRES_URL=jdbc:postgresql://postgres:5432/winwin`.
PostgreSQL applies the initial username and password only when the volume is new.

### 2. Start the stack

```sh
docker compose config --quiet
docker compose up -d --build --wait
docker compose ps
```

With an older Compose version, omit `--wait` and check `docker compose ps`
until the three services are healthy. The first build downloads Maven dependencies.
Both API ports bind to loopback. The APIs share the default Compose network.
Service A calls `http://data-api:8081/api/transform` with `X-Internal-Token`.
Anyone holding that secret can call Service B directly, so keep it server-side.
The processing endpoint accepts a JSON string, including an empty string.
It returns 400 for non-string values or the null character (`\u0000`), which
PostgreSQL cannot store. If Service B is unavailable, the request returns
502 and creates no processing log entry.

### 3. Test the APIs

In PowerShell 7, the following check creates a unique test user and prints
its email. It verifies registration, login, processing, an unauthenticated
request to A and two rejected calls to B.

```powershell
pwsh -File ./scripts/smoke-test.ps1
```

Or run the requests individually in Bash with curl and jq. These credentials
are for a local test account only. A repeated registration returns 409.

```bash
api=http://localhost:8080/api
account='{"email":"a@a.com","password":"pass"}'

# Register. Expect HTTP 201.
curl -i -sS "$api/auth/register" -H 'Content-Type: application/json' -d "$account"

# Login returns HTTP 200. Capture the JWT without printing it.
token=$(curl -fsS "$api/auth/login" -H 'Content-Type: application/json' \
  -d "$account" | jq -er '.token')

# Expect HTTP 200 and {"result":"HELLO"}.
printf 'Authorization: Bearer %s\n' "$token" | \
  curl -i -sS "$api/process" -H @- -H 'Content-Type: application/json' \
  -d '{"text":"hello"}'
unset token

# Expect HTTP 401 without a bearer token and HTTP 403 without the internal token.
curl -i -sS "$api/process" -H 'Content-Type: application/json' -d '{"text":"hello"}'
curl -i -sS http://localhost:8081/api/transform \
  -H 'Content-Type: application/json' -d '{"text":"hello"}'
```

### 4. Verify the saved row

With the default database user, run this in Bash or PowerShell.

```sh
docker compose exec -T postgres psql -U winwin -d winwin -c "SELECT u.email, l.input_text, l.output_text, l.created_at FROM processing_log l JOIN users u ON u.id = l.user_id ORDER BY l.created_at DESC LIMIT 5;"
```

Look for the test email, `hello`, `HELLO` and a timestamp. If you changed
`POSTGRES_USER`, replace `-U winwin` with your chosen user. The schema is
initialized by [schema.sql](auth-api/src/main/resources/schema.sql) on startup.
Only send test data you intend to store. Input and output are saved as plain text.

Stop the stack with `docker compose down`. The named volume keeps the data.

## Local builds and tests

With JDK 21 and Maven 3.9+, run both suites and package the executable jars.
The tests use isolated data and do not require the Compose stack.

```sh
mvn -f auth-api/pom.xml clean verify
mvn -f data-api/pom.xml clean verify
```

To package without running tests, use `clean package -DskipTests` in place
of `clean verify`. When running the jars directly, export the variables from
`.env.example`, point `POSTGRES_URL` at your test database and set
`DATA_API_URL=http://127.0.0.1:8081` for auth-api.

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

Use Docker with Linux containers and Compose v2 or newer. Run the setup
and startup commands from the project root.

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

In WSL without Docker Desktop integration, use `docker.exe` instead of `docker`.

```sh
docker compose up -d --build
```

Wait until all three services are healthy before testing the APIs.

### 3. Test the APIs

Run the requests in Bash with curl and cut. Use these credentials only for a
local test account. A repeated registration returns 409.

```bash
api=http://localhost:8080/api
account='{"email":"a@a.com","password":"pass"}'

# Register. Expect HTTP 201.
curl -i -sS "$api/auth/register" -H 'Content-Type: application/json' -d "$account"

# Login returns {"token":"..."}. Capture the JWT without printing it.
curl -fsS "$api/auth/login" -H 'Content-Type: application/json' \
  -d "$account"

token="JWT from previous command"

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

### 4. Check PostgreSQL data from Bash

Run either command from any directory while the stack is running.
These examples use Docker Desktop from WSL. On Linux or macOS, use `docker`
instead of `docker.exe`. If your project folder has a different name, use
`docker.exe ps` to find the PostgreSQL container name. If you changed
`POSTGRES_USER`, replace `-U winwin` with your database user.

```bash
# List users without printing password hashes.
docker.exe exec winwin-postgres-1 psql -U winwin -d winwin -c 'SELECT id, email, length(password_hash) AS hash_length FROM users;'

# Show the 10 most recent requests, newest first.
docker.exe exec winwin-postgres-1 psql -U winwin -d winwin -c 'SELECT l.created_at, u.email, l.input_text, l.output_text FROM processing_log l JOIN users u ON u.id = l.user_id ORDER BY l.created_at DESC LIMIT 10;'
```

After the example above, look for `a@a.com`, `hello`, `HELLO` and a timestamp.
At startup, auth-api runs [Flyway migration V1](auth-api/src/main/resources/db/migration/V1__create_users_and_processing_log.sql)
to create `users` and `processing_log`. Existing installations keep their data.
Flyway records applied migrations in `flyway_schema_history`.

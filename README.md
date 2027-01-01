# DineCore

Kotlin JVM project using Gradle (Kotlin DSL).

## Build

Generate the Gradle wrapper (if you don't have one yet):

```
  gradle wrapper --gradle-version 8.12
```

Build and run:

```
./gradlew build
./gradlew :features:config:bootRun
```

## Run with Docker

Start Docker Desktop, then from the repository root run:

```sh
docker compose up --build -d
docker compose ps
```

Compose starts PostgreSQL and waits for it to become healthy before starting the app. On app startup, SQLDelight initializes the schema through the HikariCP connection pool. The frontend is bundled into the app image and is available at [http://localhost:8080](http://localhost:8080).

Sign in with the local development admin account:

```text
User ID: admin
Password: dinecore-admin-dev-only
```

These credentials are for local development only. You can override them with the `DB_PASSWORD`, `BOOTSTRAP_ADMIN_USER_ID`, and `BOOTSTRAP_ADMIN_PASSWORD` environment variables before starting Compose. PostgreSQL is also exposed on port `5432`; its data persists in the `dinecore-postgres-data` volume.

To view app logs or stop the stack:

```sh
docker compose logs -f app
docker compose down
```

`docker compose down` preserves the database volume. Use `docker compose down -v` only when you intend to delete the local database data.

## Project layout
- features/login — authentication and user-management module
- features/employee-tracking — attendance module
- features/common — shared outcomes and utilities
- features/config — Spring Boot application and runtime configuration
- databases/postgresql — PostgreSQL JDBC driver and SQLDelight schemas/queries
- frontend — separate npm/Vite project

## Employee tracking

The API uses PostgreSQL, HikariCP, and SQLDelight. Schemas and type-safe queries are defined in `.sq` files under `databases/postgresql/src/main/sqldelight/dinecore/data/postgresql`; the app initializes the SQLDelight schema at startup. For a manual run outside Docker, configure:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/dinecore"
$env:DB_USER = "dinecore"
$env:DB_PASSWORD = "<your-local-database-password>"
$env:BOOTSTRAP_ADMIN_USER_ID = "admin"
$env:BOOTSTRAP_ADMIN_PASSWORD = "<a-password-of-at-least-12-characters>"
$env:RESTAURANT_NAME = "Your Restaurant"
gradle :features:config:bootRun
```

The configured PostgreSQL database must already exist. The first admin is created only when no admin account exists; startup never resets an existing admin password. If bootstrap credentials are omitted, the API logs a warning and no user can sign in until an admin is provisioned.

Run the frontend separately with `npm --prefix frontend run dev`; Vite proxies `/api`, `/greet`, and `/health` to the API on port 8080. For deployment, configure `DATABASE_URL` (as a JDBC URL), `DB_USER`, `DB_PASSWORD`, `BOOTSTRAP_ADMIN_USER_ID`, `BOOTSTRAP_ADMIN_PASSWORD`, and optionally `RESTAURANT_NAME` in the service environment. Enable `SESSION_COOKIE_SECURE=true` when serving the application over HTTPS. Do not commit credentials.

Admins can create employee/admin accounts, change roles and active status, reset passwords, and view/edit/delete attendance records. Employees can only view their own attendance and check themselves in or out. Passwords must be at least 12 characters; BCrypt passwords are limited to 72 UTF-8 bytes. Login uses a session cookie and CSRF protection. SQL is defined in SQLDelight `.sq` files; service operations return typed `Outcome` success/error values that the API maps to HTTP responses.

## Deployment to Railway (summary)

- Added Docker-based deployment and Railway configuration:
  - Root Dockerfile: multi-stage build that builds the frontend (Vite) and the backend (`features:config` module), copies frontend/dist into its resources, and produces a runnable Spring Boot jar.
  - frontend/Dockerfile: static-site Dockerfile (nginx) for optional separate frontend deployment.
  - railway.json: simplified to allow Railway auto-detection (removed custom build block).
  - Procfile and .dockerignore files added for local/dev convenience.

- Notes and recommendations:
  - Short-term: frontend is bundled into the backend jar to make the site immediately available under the backend service.
  - Long-term: split the frontend into its own static deploy (CDN or Railway static service) so frontend-only changes don't trigger backend rebuilds.

- Quick deploy steps:
  - Connect the GitHub repo to Railway and enable auto-deploy, or use the Railway CLI:
    railway link --project <project_id>
    railway up --env <env_id>
  - For a custom domain, add the domain in Railway and follow the DNS instructions (CNAME for www, TXT _railway-verify). Ensure DNS records are set DNS-only (no proxy) so Railway can provision TLS.

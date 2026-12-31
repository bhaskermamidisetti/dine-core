# DineCore

Kotlin JVM project using Gradle (Kotlin DSL).

## Build

Generate the Gradle wrapper (if you don't have one yet):

```
gradle wrapper --gradle-version 8.6
```

Build and run:

```
./gradlew build
./gradlew run
```

## Project layout
- src/main/kotlin — application code
- src/test/kotlin — tests

## Employee tracking

The API uses PostgreSQL and applies schema changes with Flyway at startup. Set the following environment variables for a local run:

```powershell
$env:DB_USER = "dinecore"
$env:DB_PASSWORD = "<your-local-database-password>"
$env:BOOTSTRAP_ADMIN_USER_ID = "admin"
$env:BOOTSTRAP_ADMIN_PASSWORD = "<a-password-of-at-least-12-characters>"
$env:RESTAURANT_NAME = "Your Restaurant"
gradle :features:bootRun
```

The configured PostgreSQL database must already exist. The default JDBC URL is `jdbc:postgresql://localhost:5432/dinecore`; set `DATABASE_URL` to override it. The first admin is created only when no admin account exists. Startup never resets an existing admin password. If bootstrap credentials are omitted, the API logs a warning and no user can sign in until an admin is provisioned.

Run the frontend separately with `npm --prefix frontend run dev`; Vite proxies `/api`, `/greet`, and `/health` to the API on port 8080. For deployment, configure `DATABASE_URL` (as a JDBC URL), `DB_USER`, `DB_PASSWORD`, `BOOTSTRAP_ADMIN_USER_ID`, `BOOTSTRAP_ADMIN_PASSWORD`, and optionally `RESTAURANT_NAME` in the service environment. Enable `SESSION_COOKIE_SECURE=true` when serving the application over HTTPS. Do not commit credentials.

Admins can create employee/admin accounts, change roles and active status, reset passwords, and view/edit/delete attendance records. Employees can only view their own attendance and check themselves in or out. Passwords must be at least 12 characters; BCrypt passwords are limited to 72 UTF-8 bytes. Login uses a session cookie and CSRF protection. Repository SQL is kept in `apis/src/main/resources/application.yml` under `dine.queries`; service operations return typed `Outcome` success/error values that the API maps to HTTP responses.

## Deployment to Railway (summary)

- Added Docker-based deployment and Railway configuration:
  - Root Dockerfile: multi-stage build that builds the frontend (Vite) and the backend (features module), copies frontend/dist into features/src/main/resources/static, and produces a runnable Spring Boot jar.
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

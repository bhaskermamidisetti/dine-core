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

## Deployment to Railway (summary)

- Added Docker-based deployment and Railway configuration:
  - Root Dockerfile: multi-stage build that builds the frontend (Vite) and the backend (apis module), copies frontend/dist into apis/src/main/resources/static, and produces a runnable Spring Boot jar.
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


# Auth App — Run Locally and Deploy to Production

This project is a Spring Boot 3.2 (Java 21) backend using PostgreSQL, JPA, Flyway, Spring Security (JWT), Springdoc OpenAPI, and Actuator.

- Default base path: `/api`
- Health: `/api/actuator/health`
- Swagger UI: `/api/swagger-ui.html`


## Config profiles and files
Spring configuration is split by environment. The default `application.yml` contains common settings, and you can override with profiles:

- `src/main/resources/application.yml` (default/common)
- `src/main/resources/application-local.yml` (local overrides)
- `src/main/resources/application-stg.yml` (staging)
- `src/main/resources/application-prod.yml` (production)

Activate a profile via env var:

```bash
export SPRING_PROFILES_ACTIVE=local   # or stg, prod
```

Common environment variables (read by all profiles):
- `DB_URL` — JDBC URL to PostgreSQL (default `jdbc:postgresql://localhost:5432/authdb`).
- `DB_USER` — DB username (default `postgres`).
- `DB_PASS` — DB password (default `password`).
- `JWT_SECRET` — JWT HMAC secret (REQUIRED in stg/prod).
- `JWT_EXPIRATION` — Access token TTL in ms (default `3600000`).
- `JWT_REFRESH_EXPIRATION` — Refresh token TTL in ms (default `86400000`).
- `SERVER_PORT` — Optional port override (default `8080`).


## Run locally — Two approaches
You can run with only Docker, or run the app from IntelliJ for easy debugging while Docker provides Postgres.

### Approach 1: "As-is" (All in Docker or Maven)

Option 1A — Everything with Docker Compose:

```bash
# Build and start Postgres + App
docker compose -f docker-compose.local.yml up --build

# App: http://localhost:8080/api/swagger-ui.html
# Health: http://localhost:8080/api/actuator/health
```

Option 1B — Run app with Maven on your machine and DB locally or via Compose:

1) If you want a Dockerized Postgres locally:
```bash
docker compose -f docker-compose.db.yml up -d  # starts Postgres only (port 5432)
```

2) Set env vars and run the app:
```bash
export SPRING_PROFILES_ACTIVE=local
export DB_URL="jdbc:postgresql://localhost:5432/authdb"
export DB_USER=postgres
export DB_PASS=password
export JWT_SECRET="change_me_local"

./mvnw spring-boot:run
# or build and run
# ./mvnw clean package -DskipTests && java -jar target/auth-app-0.0.1-SNAPSHOT.jar
```


### Approach 2: Dockerized DB + IntelliJ Run/Debug
This approach uses Docker Compose for Postgres only, while you start the Spring Boot app from IntelliJ (Run/Debug) for the best developer experience.

1) Start Postgres with Docker Compose:
```bash
docker compose -f docker-compose.db.yml up -d
```

2) IntelliJ configuration:
- Open the project in IntelliJ IDEA.
- Add a Run/Debug Configuration: "Spring Boot" → Main class `com.example.authapp.AuthAppApplication`.
- Environment variables (Run/Debug Config → Environment):
  - `SPRING_PROFILES_ACTIVE=local`
  - `DB_URL=jdbc:postgresql://localhost:5432/authdb`
  - `DB_USER=postgres`
  - `DB_PASS=password`
  - `JWT_SECRET=change_me_local`
- Apply and press Run or Debug.

3) Verify endpoints:
- Swagger: http://localhost:8080/api/swagger-ui.html
- Health: http://localhost:8080/api/actuator/health


## Production deployment — Quick guide

1) Build the production image:
```bash
docker build -f Dockerfile.backend -t your-registry/auth-app:1.0.0 .
docker push your-registry/auth-app:1.0.0
```

2) Use a managed PostgreSQL (RDS/Cloud SQL/Azure Postgres/etc.).

3) Configure environment variables securely:
- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL=jdbc:postgresql://<db-host>:5432/authdb`
- `DB_USER=<db_user>`
- `DB_PASS=<db_pass>`
- `JWT_SECRET=<super_long_random_secret>`
- Optionally tune: `JWT_EXPIRATION`, `JWT_REFRESH_EXPIRATION`, `SERVER_PORT`.

4) Run the container (example single VM):
```bash
docker run -d --restart=always --name auth-app -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e DB_URL="jdbc:postgresql://<db-host>:5432/authdb" \
  -e DB_USER="<db_user>" \
  -e DB_PASS="<db_pass>" \
  -e JWT_SECRET="<super_long_random_secret>" \
  your-registry/auth-app:1.0.0
```

5) Kubernetes (sketch): create a `Secret` (DB creds, `JWT_SECRET`) and a `ConfigMap` (other props), then a `Deployment` with `SPRING_PROFILES_ACTIVE=prod`, `livenessProbe` and `readinessProbe` on `/api/actuator/health`, and a `Service` in front. Place an Ingress/ALB as needed.

6) Migrations: Flyway runs at startup; ensure the DB user has DDL rights or run Flyway separately in CI/CD using the `flyway-maven-plugin`.

7) Logs & Observability: logs go to stdout; capture via your platform. Consider reducing log level to INFO/ERROR in prod.

8) Security checklist:
- Always set a strong `JWT_SECRET`.
- Use HTTPS in front of the service.
- Restrict DB network access and rotate credentials regularly.


## Troubleshooting
- DB connection errors: verify the DB host/port, credentials, and correct `DB_URL` (`jdbc:postgresql://<host>:5432/authdb`).
- Schema validation or migration errors: check Flyway logs; ensure user permissions.
- Swagger not found: include context path `/api` → `http://<host>:8080/api/swagger-ui.html`.

# Mini Workflow System

A lightweight workflow and task management project built with `Java 17`, `Spring Boot`, `Spring Data JPA`, `MySQL`, `Redis`, and plain `HTML / JavaScript`.

## Current Capabilities

- User registration and login
- JWT access token authentication
- Refresh token rotation and logout token revocation through an `HttpOnly` cookie
- Role-based access control with `ADMIN` and `USER`
- Hardened startup checks for JWT secrets and bootstrap admin credentials
- Create, read, update, delete tasks
- Task status updates
- Task priority and due date support
- Fuzzy keyword search
- Status and priority filters
- Paged task queries
- Upcoming deadline reminders
- Admin audit trail for auth and task events
- Redis-backed caching
- Swagger / OpenAPI docs
- Actuator health, info, and metrics endpoints
- Flyway database migrations
- Single-page web UI
- Unit and integration tests
- Docker Compose deployment

## Tech Stack

- Java 17
- Spring Boot 3.3.5
- Spring Security
- Spring Data JPA
- MySQL
- Redis
- Flyway
- Spring Boot Actuator
- HTML / CSS / JavaScript

## Project Structure

```text
src/main/java/com/example/workflow
|-- config
|-- controller
|-- dto
|-- entity
|-- exception
|-- repository
|-- security
|-- service
`-- specification
```

## Run Locally

### 1. Start dependencies

You need:

- MySQL 8+
- Redis 7+

If you prefer Docker for dependencies only:

```powershell
docker compose up -d mysql redis
```

### 2. Run the application

Use the local Maven settings file so dependencies are cached inside the project:

```powershell
$env:JWT_SECRET="replace-with-at-least-32-random-characters"
mvn -s ".\maven-settings.xml" spring-boot:run
```

### 3. Open the app

- Web UI: [http://localhost:8080](http://localhost:8080)
- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- Actuator health: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- Actuator info: [http://localhost:8080/actuator/info](http://localhost:8080/actuator/info)

## Run With Docker

```powershell
docker compose up --build
```

This starts:

- `app`
- `mysql`
- `redis`

Before running Docker, define the values listed in [`.env.example`](C:/Users/meowcolate/Desktop/java%20project%20-mini-workflow-system/.env.example) in your shell or in a local `.env` file.

## Environment Variables

Security-sensitive values must be provided explicitly:

```bash
DB_HOST=localhost
DB_PORT=3306
DB_NAME=mini_workflow
DB_USERNAME=root
DB_PASSWORD=root
REDIS_HOST=localhost
REDIS_PORT=6379
JWT_SECRET=replace-with-at-least-32-random-characters
JWT_EXPIRATION=900000
JWT_REFRESH_EXPIRATION=604800000
ALLOWED_ORIGINS=http://localhost:8080
REFRESH_COOKIE_SECURE=false
BOOTSTRAP_ADMIN_ENABLED=false
BOOTSTRAP_ADMIN_USERNAME=admin
BOOTSTRAP_ADMIN_PASSWORD=replace-with-a-strong-admin-password-if-enabled
BOOTSTRAP_ADMIN_DISPLAY_NAME=System Admin
```

The application now fails fast when `JWT_SECRET` is missing, too short, or still using an insecure default. Bootstrap admin is disabled unless you explicitly enable it with a strong password.

## API Style

The API uses a unified response envelope:

```json
{
  "success": true,
  "message": "Tasks loaded successfully",
  "timestamp": "2026-04-09T12:00:00",
  "data": {}
}
```

Error responses follow the same wrapper and include structured status details.

Authentication responses return the access token in the JSON body and store the refresh token in an `HttpOnly` cookie so the browser UI does not persist tokens in `localStorage`.

## Main Endpoints

### Auth

- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/auth/refresh`
- `DELETE /api/auth/logout`
- `GET /api/auth/me`

### Tasks

- `POST /api/tasks`
- `GET /api/tasks?page=0&size=10&status=TODO&priority=HIGH&keyword=api`
- `GET /api/tasks/{taskId}`
- `PUT /api/tasks/{taskId}`
- `PATCH /api/tasks/{taskId}/status`
- `DELETE /api/tasks/{taskId}`
- `GET /api/tasks/reminders/upcoming?hours=24`

### Admin

- `GET /api/admin/audit-logs?page=0&size=10`

## Database Migrations

Flyway migrations are stored in:

[`src/main/resources/db/migration`](C:/Users/meowcolate/Desktop/java project -mini-workflow-system/src/main/resources/db/migration)

The schema is created and upgraded by:

- [`V1__init_schema.sql`](C:/Users/meowcolate/Desktop/java project -mini-workflow-system/src/main/resources/db/migration/V1__init_schema.sql)
- [`V2__security_and_audit_upgrade.sql`](C:/Users/meowcolate/Desktop/java project -mini-workflow-system/src/main/resources/db/migration/V2__security_and_audit_upgrade.sql)

## Testing

Run tests with:

```powershell
mvn -s ".\maven-settings.xml" test
```

Included tests:

- `AdminControllerIntegrationTest`
- `SecurityStartupValidatorTest`
- `TaskServiceTest`
- `AuthControllerIntegrationTest`
- `TaskControllerIntegrationTest`

## Upgrade Roadmap

### Phase 1

- Flyway migrations
- Unified API response envelope
- Actuator endpoints

### Phase 2

- Refresh token support
- RBAC roles
- Audit logs
- Bootstrap admin and admin-only audit view
- Startup secret validation, secure refresh cookies, and stricter CORS

### Phase 3

- Dashboard analytics
- Kanban board
- Email or WebSocket reminders
- CI/CD pipeline

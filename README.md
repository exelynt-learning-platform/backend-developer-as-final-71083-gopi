# Resource Booking System

A RESTful **Resource Booking System** built with **Spring Boot 3 / Java 17**, **Spring Security + JWT**, and **PostgreSQL/MySQL** (via JPA/Hibernate). Users can browse resources (rooms, vehicles, equipment) and manage their own reservations; administrators have full control over resources and all reservations.

---

## 1. Tech Stack

| Concern            | Technology                                   |
|---------------------|-----------------------------------------------|
| Language / Runtime  | Java 17, Spring Boot 3.3                      |
| Security            | Spring Security 6, JWT (JJWT 0.12)            |
| Persistence         | Spring Data JPA / Hibernate                   |
| Database            | PostgreSQL or MySQL (H2 for quick local demo) |
| Validation          | Jakarta Bean Validation                       |
| API Docs            | springdoc-openapi (Swagger UI)                |
| Build               | Maven                                         |

---

## 2. Features

- **JWT authentication** — `POST /auth/login` returns a signed access token.
- **RBAC** — `ADMIN` and `USER` roles enforced with `@PreAuthorize` at the controller layer.
  - `ADMIN`: full CRUD on resources and reservations, can view/manage all reservations.
  - `USER`: read-only on resources, can create reservations and view/cancel **only their own**.
- **Identity from JWT** — the authenticated principal (not any field in the request body) determines whose reservation is created; a user can never create a reservation "as" someone else.
- **Reservation statuses**: `PENDING → CONFIRMED / CANCELLED`, transitioned via a dedicated status endpoint (ADMIN) or a self-service cancel endpoint (USER, PENDING only).
- **Decimal pricing** — `price` stored as `NUMERIC(10,2)` / `BigDecimal`.
- **Filtering** — reservations can be filtered by `status`, `minPrice`, `maxPrice` (combinable), via a JPA `Specification`.
- **Pagination & sorting** — `page`, `size`, `sortBy`, `sortDir` query params on all list endpoints.
- **Validation & error handling** — consistent JSON error shape for 400/401/403/404/500 via a global `@RestControllerAdvice`.
- **Seed data** — demo `admin` / `user` accounts and sample resources created on startup.
- **API docs** — Swagger UI at `/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`; a Postman collection is also included.

---

## 3. Project Structure

```
resource-booking-system/
├── pom.xml
├── docker-compose.yml          # optional Postgres/MySQL + app stack for local dev
├── Dockerfile
├── .env.example
├── postman/
│   └── Resource-Booking-System.postman_collection.json
└── src/main/java/com/bookingsystem/
    ├── BookingSystemApplication.java
    ├── config/          # SecurityConfig, OpenApiConfig, DataSeeder
    ├── security/        # JwtService, JwtAuthFilter, UserDetailsServiceImpl, CustomUserDetails
    ├── entity/          # User, Resource, Reservation, enums (Role, ResourceType, ReservationStatus)
    ├── repository/      # Spring Data JPA repositories
    ├── specification/   # JPA Specification for reservation filtering
    ├── dto/             # request/response DTOs (auth, resource, reservation, error, common)
    ├── service/         # business logic (AuthService, ResourceService, ReservationService)
    ├── controller/      # REST controllers
    └── exception/       # custom exceptions + GlobalExceptionHandler
```

---

## 4. Prerequisites

- JDK 17+
- Maven 3.8+
- PostgreSQL 13+ **or** MySQL 8+ (or just use the bundled H2 in-memory profile to try it instantly with no DB setup)
- (Optional) Docker + Docker Compose, if you'd rather not install Postgres/MySQL locally

---

## 5. Configuration (Environment Variables)

Copy `.env.example` to `.env` (or export the variables in your shell / CI) and adjust as needed:

| Variable                | Default                                                | Description                                   |
|--------------------------|---------------------------------------------------------|------------------------------------------------|
| `SERVER_PORT`            | `8080`                                                  | HTTP port                                       |
| `SPRING_PROFILES_ACTIVE` | `postgres`                                              | `postgres`, `mysql`, or `h2`                   |
| `DB_HOST`                | `localhost`                                             | Database host                                   |
| `DB_PORT`                | `5432` (postgres) / `3306` (mysql)                      | Database port                                   |
| `DB_NAME`                | `booking_db`                                            | Database name                                   |
| `DB_USERNAME`            | `postgres` / `root`                                     | Database user                                   |
| `DB_PASSWORD`            | `postgres` / `root`                                     | Database password                               |
| `DDL_AUTO`               | `update`                                                | Hibernate `ddl-auto` (`validate` in production) |
| `SHOW_SQL`               | `false`                                                 | Log generated SQL                               |
| `JWT_SECRET`             | *(dev default, change in prod)*                         | HMAC signing key, **must be ≥ 32 characters**  |
| `JWT_EXPIRATION_MS`      | `3600000` (1 hour)                                      | Access token lifetime in milliseconds           |
| `SEED_DATA`              | `true`                                                  | Seed demo users/resources on startup            |
| `SEED_ADMIN_USERNAME`    | `admin`                                                 | Seeded admin username                           |
| `SEED_ADMIN_PASSWORD`    | `Admin@123`                                             | Seeded admin password                           |
| `SEED_USER_USERNAME`     | `user`                                                  | Seeded user username                            |
| `SEED_USER_PASSWORD`     | `User@123`                                              | Seeded user password                            |

Spring profile files:
- `application.yml` — common config, reads env vars with sensible dev defaults.
- `application-postgres.yml` — PostgreSQL datasource + dialect.
- `application-mysql.yml` — MySQL datasource + dialect.
- `application-h2.yml` — in-memory H2 for zero-setup local testing (also enables `/h2-console`).

---

## 6. Database Setup

### Option A — Docker (fastest)

```bash
docker compose up -d postgres     # or: docker compose up -d mysql
```

This starts a `booking_db` database matching the defaults above.

### Option B — Local install

**PostgreSQL:**
```sql
CREATE DATABASE booking_db;
```

**MySQL:**
```sql
CREATE DATABASE booking_db;
```

Hibernate (`ddl-auto=update`) will create the `users`, `resources`, and `reservations` tables automatically on first run — no manual migration scripts required for this project.

### Option C — No database install at all (H2)

```bash
export SPRING_PROFILES_ACTIVE=h2
```
Runs entirely in-memory; data resets on restart. Great for a first look or automated tests.

---

## 7. Running the Application

```bash
# 1. Clone / unzip the project, then from the project root:
cd resource-booking-system

# 2. Configure environment (edit .env or export vars manually)
cp .env.example .env

# 3a. Run against Postgres (default) or MySQL
mvn spring-boot:run

# 3b. ...or run instantly with the in-memory H2 profile
mvn spring-boot:run -Dspring-boot.run.profiles=h2

# 3c. ...or build and run the jar
mvn clean package -DskipTests
java -jar target/resource-booking-system-1.0.0.jar
```

The app starts on `http://localhost:8080` (or `SERVER_PORT`).

On first boot, seed data is inserted (unless `SEED_DATA=false`):

| Username | Password    | Role  |
|----------|-------------|-------|
| `admin`  | `Admin@123` | ADMIN |
| `user`   | `User@123`  | USER  |

Four sample resources (two rooms, a vehicle, a projector) are seeded as well.

---

## 8. API Documentation

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Postman collection:** `postman/Resource-Booking-System.postman_collection.json` — import into Postman, run the "Login as Admin" / "Login as User" requests first (they auto-populate `{{adminToken}}` / `{{userToken}}` collection variables used by the rest of the requests).

In Swagger UI, click **Authorize**, log in via `/auth/login` in a separate call to get a token, then paste just the token (Swagger prefixes `Bearer` automatically) to unlock the protected endpoints in the UI.

---

## 9. API Reference

### Auth

| Method | Path           | Access | Description                     |
|--------|----------------|--------|----------------------------------|
| POST   | `/auth/login`  | Public | Authenticate, returns JWT token |

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}'
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "username": "admin",
  "role": "ADMIN",
  "expiresInMs": 3600000
}
```

Use it on subsequent requests:
```bash
-H "Authorization: Bearer <token>"
```

### Resources

| Method | Path                     | Access        | Description                       |
|--------|--------------------------|---------------|-------------------------------------|
| GET    | `/api/resources`         | Any authenticated user | Paginated list (`page`,`size`,`sortBy`,`sortDir`) |
| GET    | `/api/resources/{id}`    | Any authenticated user | Get a single resource               |
| POST   | `/api/resources`         | ADMIN         | Create a resource                   |
| PUT    | `/api/resources/{id}`    | ADMIN         | Update a resource                   |
| DELETE | `/api/resources/{id}`    | ADMIN         | Delete a resource                   |

`ResourceRequest` body:
```json
{
  "name": "Conference Room A",
  "description": "Large room with projector",
  "type": "ROOM",
  "location": "Building 1, Floor 2",
  "capacity": 20,
  "available": true
}
```
`type` ∈ `ROOM | VEHICLE | EQUIPMENT | OTHER`.

### Reservations

| Method | Path                                | Access                          | Description                             |
|--------|-------------------------------------|----------------------------------|-------------------------------------------|
| GET    | `/api/reservations`                 | Any authenticated user           | ADMIN sees all; USER sees only their own. Supports filtering + pagination + sorting |
| GET    | `/api/reservations/{id}`            | Owner or ADMIN                   | Get a single reservation                  |
| POST   | `/api/reservations`                 | Any authenticated user           | Create a reservation (owner = JWT subject) |
| PUT    | `/api/reservations/{id}`            | ADMIN                            | Full update                               |
| PATCH  | `/api/reservations/{id}/status`     | ADMIN                            | Change status (e.g. confirm)              |
| PATCH  | `/api/reservations/{id}/cancel`     | Owner (PENDING only) or ADMIN    | Self-service cancel                       |
| DELETE | `/api/reservations/{id}`            | ADMIN                            | Delete a reservation                      |

**Filtering & pagination query params on `GET /api/reservations`:**

| Param       | Example                | Notes                                             |
|-------------|-------------------------|-----------------------------------------------------|
| `status`    | `PENDING`               | `PENDING`, `CONFIRMED`, or `CANCELLED`             |
| `minPrice`  | `10.00`                 | Inclusive lower bound                               |
| `maxPrice`  | `100.00`                | Inclusive upper bound                               |
| `page`      | `0`                     | Zero-based page index                               |
| `size`      | `10`                    | Page size                                           |
| `sortBy`    | `price`                 | Any reservation field, e.g. `price`, `startTime`, `createdAt`, `status` |
| `sortDir`   | `asc` / `desc`          | Defaults to `desc`                                  |

```bash
curl "http://localhost:8080/api/reservations?status=PENDING&minPrice=10&maxPrice=200&page=0&size=5&sortBy=price&sortDir=asc" \
  -H "Authorization: Bearer <token>"
```

`ReservationRequest` body (note: **no `userId` field** — the reservation is always attributed to the caller from the JWT):
```json
{
  "resourceId": 1,
  "startTime": "2027-01-10T09:00:00",
  "endTime": "2027-01-10T11:00:00",
  "price": 50.00,
  "notes": "Team planning session"
}
```

Status update (ADMIN):
```json
{ "status": "CONFIRMED" }
```

### Error Response Shape

```json
{
  "timestamp": "2026-08-29T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/reservations",
  "validationErrors": {
    "startTime": "Start time must be in the future"
  }
}
```
`validationErrors` is omitted when not applicable. `404` is returned for missing resources/reservations, `403` for RBAC/ownership violations, `401` for missing/invalid/expired tokens.

---

## 10. Security Notes

- Passwords are stored using BCrypt (`spring-security-crypto`).
- The API is fully stateless (`SessionCreationPolicy.STATELESS`) — every request must carry a valid `Authorization: Bearer <token>` header (except `/auth/login` and Swagger/OpenAPI docs).
- Method-level authorization uses `@PreAuthorize("hasRole('ADMIN')")` on admin-only endpoints, in addition to the HTTP-level `authorizeHttpRequests` rule that requires authentication everywhere else.
- Reservation ownership is enforced in the service layer: a `USER` can never read, update, or cancel another user's reservation, and the `userId` associated with a new reservation always comes from the authenticated `CustomUserDetails` principal, never from the request payload.
- In production, set a strong, randomly generated `JWT_SECRET` (32+ chars) and use `DDL_AUTO=validate` with a proper migration tool (e.g. Flyway/Liquibase) instead of `update`.

---

## 11. Testing

A minimal Spring context test (`BookingSystemApplicationTests`) boots the app against the H2 profile:

```bash
mvn test
```

For manual/exploratory testing, use the Swagger UI or the provided Postman collection (see section 8).

---

## 12. Troubleshooting

- **`app.jwt.secret must be at least 32 characters long`** — increase the length of `JWT_SECRET`.
- **Connection refused to Postgres/MySQL** — verify the DB container/service is running and `DB_HOST`/`DB_PORT` match; with Docker Compose, use `DB_HOST=postgres` (or `mysql`) when the app itself also runs inside Compose.
- **401 on every request** — confirm the `Authorization: Bearer <token>` header is present and the token hasn't expired (`JWT_EXPIRATION_MS`).
- **403 on `/api/resources` POST/PUT/DELETE as `user`** — expected; only `ADMIN` may modify resources.

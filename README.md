# Technical Assessment — User Management

[English](README.md) | [Español](README.es.md)

## 1. Purpose

This document describes the submitted solution for the room 1 user-management service. It is intended for four audiences:

- **Developer:** reproduce the environment, run the application, and modify the code.
- **QA:** run the tests, verify the contracts, and complete the evidence.
- **Analyst:** check the functional requirements, traceability, and acceptance criteria.
- **Architect:** review the architecture, technical decisions, boundaries, and extensibility.

The original Spanish requirements are preserved in [README-prueba-tecnica.md](README-prueba-tecnica.md).

## 1.1 Responsible use of artificial intelligence

Artificial intelligence was used during development and documentation as a supporting tool to:

- Analyze the assignment and check requirements coverage.
- Suggest code and test structures.
- Identify inconsistencies and opportunities for improvement.
- Propose technical documentation and draft explanations.
- Review technical decisions, execution criteria, and traceability.

Artificial intelligence is considered a productivity tool that is becoming part of the development lifecycle, not a substitute for professional responsibility. The architecture, technical decisions, repository changes, and documentation must be reviewed and validated by people before a submission is approved.

For this reason:

- All AI-generated or AI-assisted code has been integrated, checked, and validated using the available tests.
- Technical decisions require human judgment about the project's context, requirements, and constraints.
- External responses, execution results, and metrics must be verified before being presented as evidence.
- The use of AI does not remove the need for code review, quality assurance, or accountability for the product.

---

## 2. Executive summary

The solution implements a REST API with Spring Boot 3.2 and Java 17 to create and retrieve users in room 1.

Available features:

- User persistence in PostgreSQL.
- Local name, email, phone, DNI (Spanish national identity number), and role validation.
- Duplicate email detection.
- External DNI validation through MockServer.
- Email notification for `admin` users.
- SMS notification for `superadmin` users.
- Flyway migrations.
- Hexagonal architecture.
- Unit, integration, acceptance, and load tests.

Delivery status:

- **Functional implementation:** available.
- **Standard tests:** available, with local reports already present.
- **Large-scale load tests:** implemented, but not recorded as executed in this README until an actual run is available.
- **Kubernetes:** not implemented; it is not considered necessary to demonstrate the requested scope.

---

## 3. Functional scope

### 3.1 Mandatory requirements

| Requirement | Implemented decision | Outcome |
| --- | --- | --- |
| User in room 1 | The controller sets the room ID to `1` internally | POST and GET operate on that room |
| Name | Must not be blank and must have at most 6 characters | `409`, `userName` field |
| Email | Must contain `@` and `.` | `409`, `email` field |
| Role | Only `admin` and `superadmin` are accepted, case-insensitively | `409`, `role` field |
| Duplicate email | Checked before persistence and enforced by a PostgreSQL unique constraint | `409`, `email` field |
| DNI | Validated through `PATCH /check-dni` | `409` for an invalid DNI |
| Duplicate DNI | Protected by a PostgreSQL unique constraint | `409`, `dni` field |
| Phone | Required; PostgreSQL enforces uniqueness | `409`, `phone` field if duplicated |
| Persistence | JPA and PostgreSQL | User is available through GET |
| `admin` user | Sends an email with `usuario guardado` | `POST /email` |
| `superadmin` user | Sends an SMS with `usuario guardado` | `POST /sms` |
| Creation | Returns the generated ID | `201 Created` and `Location` header |
| Retrieval | User must belong to room 1 | `200` or `404` |

Name, email, phone, and DNI are required. The system performs no additional phone or DNI format validation beyond the MockServer contract.

### 3.2 Optional conditions

| Condition | Solution |
| --- | --- |
| Functional scalability | Hexagonal ports-and-adapters architecture enables new contexts to be added through independent use cases and adapters |
| Capacity | Concurrent GET tests and staged POST/GET flows |
| Kubernetes | Not required for this submission; no Kubernetes infrastructure has been added |

#### Adapting to other contexts

The application can technically be extended to additional contexts such as payments or orders for the following reasons:

- Use cases depend on ports such as `UserRepository`, `DniValidator`, and `NotificationPort`, rather than concrete implementations.
- Spring Web, JPA/PostgreSQL, and Feign are isolated in inbound and outbound adapters.
- Domain rules do not directly depend on the framework and can be reused without coupling them to users.
- The Strategy pattern allows new processing or notification approaches to be registered without changing the main use case.
- External clients can be replaced or extended through new interfaces and adapters.

Adding payments or orders would keep each context separated into its own entities, use cases, ports, and adapters. Each context would require its own API, data model and migrations, transaction rules, idempotency, error handling, and communication with external providers.

---

## 4. Architecture and technical decisions

### 4.1 Architectural style

The solution uses hexagonal architecture, also known as ports and adapters:

- **Domain:** entities, business rules, and exceptions.
- **Application:** use cases and ports.
- **Inbound adapters:** REST controller and HTTP mapping.
- **Outbound adapters:** JPA/PostgreSQL and Feign clients.
- **External services:** MockServer for DNI validation and notifications.

```text
HTTP client
    |
    v
REST controller
    |
    v
Application use case
    |                         |
    v                         v
Repository port           Validator/notifier
    |                         |
    v                         v
JPA adapter               Feign adapters
    |                         |
    v                         v
PostgreSQL                MockServer
```

### 4.2 Design patterns used

1. **Hexagonal architecture / ports and adapters:** separates the domain and application logic from infrastructure technologies.
2. **Strategy:** applies different behavior by context or role without modifying the main flow.
3. **Adapter:** isolates external services, persistence, and transport behind interfaces compatible with the internal model.
4. **Use Case / Application Service:** organizes business operations and coordinates the responsibilities needed to complete them.
5. **Repository:** abstracts data queries and storage without coupling the domain to persistence.
6. **Dependency Injection:** provides each component with its dependencies and makes implementations easier to replace.
7. **Factory through a static method:** centralizes the initial creation and validation of domain objects.
8. **DTO / Data Transfer Object and Mapper:** separates exposed or received structures from internal entities and maps between the representations.
9. **Exception translation and centralized handling:** turns technical or external errors into consistent system responses.
10. **Domain exception hierarchy:** expresses business failures through specific, related exceptions.
11. **Filters and chain of responsibility:** applies cross-cutting request processing without embedding it in each functional operation.

### 4.3 Rationale

Hexagonal architecture was chosen for:

1. Framework abstraction.
2. Infrastructure decoupling.
3. Use of design patterns.
4. Unit and integration testing.
5. Ease of replacing external services.

Benefits:

- Business rules do not depend on Spring MVC, JPA, or MockServer.
- Use cases do not know about HTTP details.
- Notification strategies are selected by role.
- PostgreSQL can be replaced without changing the domain.
- The application can be extended to other contexts without modifying core rules.

Accepted trade-offs:

- More interfaces and classes than a simple MVC application.
- Greater separation, which requires ports and adapters to be kept in sync.

### 4.4 Architectural decisions

| Decision | Reason | Consequence |
| --- | --- | --- |
| Fixed room `1` | Scope defined by the assignment | The API does not support dynamic room selection |
| Persisted IDs use `BIGINT` | Better prepared for growth | Changes the initial `SERIAL` type through a Flyway migration |
| Flyway with seed data | Reproduces the minimum schema and rooms | Room 1 must exist before retrieving or creating users |
| Feign for external services | Configurable HTTP separation | The external URL is defined in configuration |
| Strategy by role | Extensibility without changing the core use case | A strategy must be registered for each role |
| Persist before notifying | Prevents data loss if an external channel fails | A failed notification does not roll back user creation |
| `users_test` database for tests | Isolates automated test data | Tests must not use the main database |
| Limit of 50,000 flows | Prevents accidental bulk writes | Requires explicit confirmation through a property |

---

## 5. Technology stack

| Component | Technology |
| --- | --- |
| Language | Java 17 |
| Framework | Spring Boot 3.2.0 |
| Persistence | Spring Data JPA/Hibernate |
| Database | PostgreSQL 17 |
| Migrations | Flyway |
| External HTTP client | Spring Cloud OpenFeign |
| HTTP mock | MockServer |
| Containers | Docker Compose |
| Build | Maven |
| Java tests | JUnit 5, Spring Boot Test, AssertJ |
| Failsafe tests | Maven Failsafe |
| Java HTTP load tests | Java HTTP Client and thread pool |
| OpenAPI contract | springdoc-openapi/Swagger |

### 5.1 Technology consistency

Java and Maven are the official technologies for building, testing, and validating the entire submission. No additional technology is required to:

- Run unit tests.
- Run integration tests.
- Run acceptance tests.
- Run the Java capacity load test.
- Measure POST/GET latency.
- Generate Maven reports.

---

## 6. HTTP contract

### 6.0 OpenAPI/Swagger documentation

Once the application is running, interactive documentation is available at:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Swagger documents the `POST /users` and `GET /users/{userId}` operations, their request bodies, responses, and main examples. The documentation is generated from the code using OpenAPI annotations and does not change the existing HTTP contract.

### 6.1 Create a user

```http
POST /users
Content-Type: application/json
```

```json
{
  "name": "pablo",
  "email": "email@email.com",
  "phone": "677998899",
  "rol": "admin",
  "dni": "23454234W"
}
```

Response:

```http
HTTP/1.1 201 Created
Location: /users/123
```

```json
{
  "id": 123
}
```

Do not confuse the input field `rol` with the persisted role field. Both accept `admin` and `superadmin`.

### 6.2 Retrieve a user

```http
GET /users/{id}
```

Responses:

- `200 OK`: the user exists and belongs to room 1.
- `404 Not Found`: the user does not exist or does not belong to room 1.

### 6.3 Conflict and error responses

Conflict example:

```json
{
  "code": 409,
  "message": "error validation email"
}
```

Possible fields:

- `email`
- `dni`
- `phone`
- `role`
- `userName`

Other results:

- `404 Not Found`: user or room does not exist.
- `502 Bad Gateway`: external service is unavailable or returns an unexpected response during DNI validation.
- `500 Internal Server Error`: unhandled error that should be investigated using the application log.

---

## 7. Prerequisites and configuration

### 7.1 Prerequisites

| Tool | Purpose | Check |
| --- | --- | --- |
| Java 17 | Compile and run Spring Boot | `java -version` |
| Maven | Build and run tests | `mvn -version` |
| Docker Desktop or Docker Engine | Start PostgreSQL and MockServer | `docker info` |
| Docker Compose | Orchestrate local containers | `docker compose version` |
| Git | Clone and version the repository | `git --version` |

### 7.2 Ports and databases

| Resource | Address |
| --- | --- |
| Spring API | `http://localhost:8080` |
| PostgreSQL | `localhost:5432` |
| Development database | `users` |
| Test database | `users_test` |
| MockServer | `http://localhost:1080` |

Documented local credentials:

- Username: `user`
- Password: `password`

These credentials are intended exclusively for the local test environment. They must not be reused in production.

### 7.3 Spring profiles

| Environment | Configuration | Database |
| --- | --- | --- |
| Development | `application.yml` | `users` |
| Tests | `application-test.yml` and `@ActiveProfiles("test")` | `users_test` |

Flyway is enabled in both profiles. Hibernate uses `ddl-auto: none`; the schema must be created by Flyway migrations.

---

## 8. Starting the environment

### 8.1 Start Docker

From the repository root:

```powershell
docker compose -f docker/docker-compose.yml up -d
docker compose -f docker/docker-compose.yml ps
docker info
```

Confirm that `postgres` and `mockserver` are running.

For the profile with lower MockServer log retention:

```powershell
docker compose `
  -f docker/docker-compose.yml `
  -f docker/docker-compose.load-test.yml `
  up -d
```

### 8.2 Create or check the test database

Docker initialization creates `users_test` through [docker/postgres-init/01-create-test-database.sql](docker/postgres-init/01-create-test-database.sql).

Check:

```powershell
docker exec postgres_db psql -U user -d users_test -c "SELECT 1;"
```

If the PostgreSQL volume existed before the test database was added, it can be created manually:

```powershell
docker exec postgres_db psql -U user -d postgres -c "CREATE DATABASE users_test;"
```

Check MockServer:

```powershell
curl.exe http://localhost:1080/mockserver/status
```

---

## 9. Running the application

### 9.1 Build

From the repository root:

```powershell
mvn clean package
```

The generated package will be at:

```text
target/code-0.0.1-SNAPSHOT.jar
```

### 9.2 Run the application

With Docker running and PostgreSQL prepared:

```powershell
java -jar target/code-0.0.1-SNAPSHOT.jar
```

The application should start at `http://localhost:8080`.

The initial Flyway migration creates the `rooms` and `users` tables and inserts the initial rooms. Room `1` must exist before users can be created or retrieved.

Logs are written to the console and to `logs/capgemini-test.log`, with size-based rotation and limited retention. Normal requests are logged at DEBUG; slow requests (at least 1 second by default) and 5xx responses are logged at INFO. The correlation ID is returned in `X-Correlation-ID` and appears in the logs.

The configuration can be adjusted through these environment variables:

| Variable | Default | Purpose |
| --- | --- | --- |
| `APP_LOG_LEVEL` | `INFO` | Application log level; use `DEBUG` to see request/controller details |
| `SLOW_REQUEST_THRESHOLD_MS` | `1000` | Threshold, in milliseconds, for logging slow requests at INFO |
| `LOG_FILE` | `logs/capgemini-test.log` | Log file path |
| `LOG_MAX_FILE_SIZE` | `10MB` | Maximum file size before rotation |
| `LOG_MAX_HISTORY` | `7` | Maximum number of rotated files to retain |
| `LOG_TOTAL_SIZE_CAP` | `100MB` | Total size limit for rotated files |
| `FEIGN_LOG_LEVEL` | `INFO` | Feign logger level; use `DEBUG` to enable BASIC traces |
| `SQL_LOG_LEVEL` | `OFF` | Hibernate SQL log level |
| `SQL_BIND_LOG_LEVEL` | `OFF` | Hibernate SQL parameter log level |

### 9.3 Manual verification

The Postman collection is available at [postman/capgemini.postman_collection.json](postman/capgemini.postman_collection.json).
An HTTPie Desktop-compatible collection is also available at [postman/httpie-collection-capgemini.json](postman/httpie-collection-capgemini.json).

Recommended manual flow:

1. Check `GET /users/1`.
2. Create an `admin` user.
3. Confirm the `201` response.
4. Retrieve the returned ID.
5. Check the mocked email.
6. Create a `superadmin` user.
7. Confirm the SMS call.
8. Repeat the same email to check for a `409`.
9. Try DNI `99999999w` to check the external conflict.

### 9.4 MockServer

Available contracts:

| Method | Path | Result |
| --- | --- | --- |
| `PATCH` | `/check-dni` | `409` for `99999999w`; `200` for other configured DNIs |
| `POST` | `/email` | `200` and mocked response body |
| `POST` | `/sms` | `200` and mocked response body |

---

## 10. Testing strategy

### 10.1 Testing pyramid

| Level | Goal | Tool |
| --- | --- | --- |
| Unit | Isolated rules and adapter behavior | JUnit/Spring Test |
| Integration | Real contracts with PostgreSQL, Flyway, and MockServer | `UserApiIntegrationTest` |
| Acceptance | End-to-end HTTP flows from the client | Failsafe `*IT` |
| Load | Concurrency and staged volumes | Java HTTP Client and Maven |

### 10.2 Unit tests

They cover:

- Name, email, and role validation.
- Required fields.
- DNI validation.
- Duplicate email.
- Persistence of created users.
- Notification failure after persistence.
- HTTP request bodies.
- Email and SMS strategies.

### 10.3 Integration tests

`UserApiIntegrationTest` covers:

- Flyway and migrations.
- The `users_test` database.
- Creation and retrieval.
- Room isolation.
- Exact external contracts.
- Conflicting DNI.
- Database unique constraints.
- Continuation when notification fails after persistence.

### 10.4 Acceptance tests

The `*IT` classes run by Failsafe cover:

- `admin` creation and retrieval.
- `superadmin` creation and SMS.
- Invalid name, email, DNI, and role.
- No external call when local validation fails.
- Sequential POST/GET flow and basic latency measurement.

---

## 11. Running tests

### 11.1 Standard suite

With PostgreSQL and MockServer running:

```powershell
mvn clean verify
```

Maven sequence:

1. Cleans `target`.
2. Compiles production and test code.
3. Runs unit and integration tests with Surefire.
4. Runs `*IT` classes with Failsafe.
5. Generates reports under `target`.

`mvn clean verify` does not run the 50,000-flow load test by itself. The load test is not part of the standard test lifecycle and must be selected explicitly.

### 11.2 Pre-Maven checks

```powershell
java -version
mvn -version
docker compose -f docker/docker-compose.yml ps
docker exec postgres_db psql -U user -d users_test -c "SELECT 1;"
curl.exe http://localhost:1080/mockserver/status
```

All commands above must be run from the repository root and complete without errors.

### 11.3 Large-scale load test only

The Java test supports up to 50,000 flows:

```powershell
mvn clean verify `
  -Dcapacity.test.flows=50000 `
  -Dcapacity.test.confirm=users_test `
  -Dtest=UserCapacityLoad `
  -DskipITs
```

The run requires:

- PostgreSQL on port `5432`.
- The `users_test` database.
- MockServer on port `1080`.
- The `test` profile.
- The application started by the test on a random port.

Safeguards:

- Between 1 and 50,000 flows.
- More than 1,000 flows requires `-Dcapacity.test.confirm=users_test`.
- More than 50,000 flows is rejected.
- Created records are deleted at the end.
- MockServer logs are cleared in batches.
- `-DskipITs` prevents Failsafe from also running acceptance tests during `verify`.

---

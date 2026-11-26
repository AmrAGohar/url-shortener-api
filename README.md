# URL Shortener API

A RESTful URL shortening service built with Spring Boot 3. It generates short codes for long URLs, tracks click statistics, enforces URL safety through domain blocklists and Google Safe Browsing integration, and provides JWT-based authentication with role-based access control.

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Architecture Overview](#architecture-overview)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Installation and Setup](#installation-and-setup)
- [Configuration Reference](#configuration-reference)
- [API Documentation](#api-documentation)
- [Database Schema](#database-schema)
- [Authentication and Security](#authentication-and-security)
- [Request Lifecycle](#request-lifecycle)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)
- [Future Improvements](#future-improvements)

## Features

- **URL Shortening** — generate 6-character alphanumeric short codes for any HTTP/HTTPS URL
- **Click Tracking** — count redirects per short URL with a top-5 leaderboard on the admin dashboard
- **Anonymous and Authenticated Usage** — anyone can shorten URLs; anonymous links expire after a configurable TTL (default: 1 hour), while authenticated users' links persist indefinitely
- **User Registration and Login** — username/password registration with SHA-256 client-side prehashing and BCrypt server-side hashing
- **JWT Authentication** — stateless Bearer token auth with configurable expiration (default: 24 hours)
- **Role-Based Access Control** — `USER` and `ADMIN` roles; admin endpoints require `ADMIN`
- **URL Safety** — block dangerous URLs via a managed domain blocklist and optional Google Safe Browsing API integration
- **Admin Dashboard** — total URL count and top-5 most-clicked URLs
- **Blocked Domain Management** — CRUD for domain patterns that prevent URL creation
- **Automatic Cleanup** — a scheduled task removes expired URLs from the database every 10 minutes
- **Database Migrations** — schema managed by Flyway; Hibernate runs in `validate` mode
- **Data Seeding** — on startup, seeds default blocked domain patterns and an admin user (`admin` / `admin123`)

## Technology Stack

| Layer        | Technology                        | Version  |
|--------------|-----------------------------------|----------|
| Language     | Java                              | 17       |
| Framework    | Spring Boot                       | 3.3.5    |
| Security     | Spring Security + JWT (jjwt)      | 0.12.6   |
| Persistence  | Spring Data JPA + Hibernate       | —        |
| Database     | H2 (dev, in-memory) / MySQL       | —        |
| Migrations   | Flyway                            | —        |
| Build        | Maven                             | —        |
| Testing      | JUnit 5 + Mockito + MockMvc       | —        |

## Architecture Overview

```mermaid
graph TD
    Client[Angular Frontend / Any HTTP Client]
    API[Spring Boot REST API :8080]
    Security[Spring Security + JWT Filter]
    Controllers[Controllers]
    Services[Services]
    Repos[JPA Repositories]
    DB[(H2 / MySQL Database)]
    SafeBrowsing[Google Safe Browsing API]
    Scheduler[Scheduled Cleanup Task]

    Client -->|HTTP requests| API
    API --> Security
    Security --> Controllers
    Controllers --> Services
    Services --> Repos
    Services -->|optional| SafeBrowsing
    Repos --> DB
    Scheduler -->|every 10 min| Repos
```

The application follows a layered architecture:

1. **Controllers** receive HTTP requests, perform input validation via Jakarta Bean Validation, and delegate to services.
2. **Services** contain business logic: URL validation, short code generation with collision retry, expiration handling, and safety checks.
3. **Repositories** are Spring Data JPA interfaces that generate queries from method names.
4. **Entities** map to database tables via JPA annotations.
5. **DTOs** (Java records) define request/response contracts and carry validation annotations.
6. **Exception Handlers** translate domain exceptions into structured JSON error responses.

## Project Structure

```
src/main/java/com/urlshortener/
├── UrlShortenerApplication.java      # Entry point, @EnableScheduling
├── config/
│   ├── SecurityConfig.java           # CORS, CSRF, endpoint authorization, BCrypt
│   ├── JwtAuthFilter.java            # Extracts and validates Bearer tokens
│   ├── DataSeeder.java               # Seeds admin user and default blocked domains
│   └── ExpiredUrlCleanupTask.java    # @Scheduled cleanup of expired URLs
├── controller/
│   ├── AuthController.java           # POST /api/v1/auth/login, /register
│   ├── ShortUrlController.java       # POST & GET /api/v1/short-urls
│   ├── UrlRedirectController.java    # GET /{shortCode} → 302 redirect
│   ├── DashboardController.java      # GET /api/v1/admin/dashboard
│   └── BlockedDomainController.java  # CRUD /api/v1/admin/blocked-domains
├── dto/
│   ├── AuthRequest.java              # username, password (validated)
│   ├── AuthResponse.java             # token, username, role
│   ├── CreateShortUrlRequest.java    # longUrl (validated), expiresAt
│   ├── ShortUrlResponse.java         # id, shortCode, shortUrl, originalUrl, timestamps
│   ├── DashboardResponse.java        # totalUrls, topUrls[]
│   ├── BlockedDomainRequest.java     # pattern, reason (validated)
│   └── BlockedDomainResponse.java    # id, pattern, reason, createdAt
├── entity/
│   ├── ShortUrl.java                 # short_urls table
│   ├── User.java                     # users table, Role enum (USER, ADMIN)
│   └── BlockedDomain.java            # blocked_domains table
├── exception/
│   ├── GlobalExceptionHandler.java   # @RestControllerAdvice
│   ├── InvalidUrlException.java
│   ├── ShortUrlNotFoundException.java
│   └── UnsafeUrlException.java
├── repository/
│   ├── ShortUrlRepository.java
│   ├── UserRepository.java
│   └── BlockedDomainRepository.java
├── service/
│   ├── ShortUrlService.java          # Core shortening logic
│   ├── JwtService.java               # Token generation and parsing (HS384)
│   └── UrlSafetyService.java         # Blocklist + Google Safe Browsing
└── util/
    └── ShortCodeGenerator.java       # SecureRandom 6-char alphanumeric codes
```

```
src/main/resources/
├── application.yml                   # All configuration
└── db/migration/
    ├── V1__create_short_urls_table.sql
    ├── V2__create_users_table.sql
    └── V3__create_blocked_domains_table.sql
```

## Prerequisites

| Tool   | Required Version | Verify Command         |
|--------|------------------|------------------------|
| Java   | 17+              | `java -version`        |
| Maven  | 3.8+             | `mvn -version`         |

> **Note:** If your system default Java is not 17+, set `JAVA_HOME` before running Maven:
> ```bash
> # Linux / macOS
> export JAVA_HOME=/path/to/jdk-17
>
> # Windows (PowerShell)
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
> ```

## Installation and Setup

### 1. Clone the Repository

```bash
git clone https://github.com/AmrAGohar/url-shortener-api.git
cd url-shortener-api
```

### 2. Database Setup

**Development (default — no setup needed):**

The application ships configured for H2 in-memory. The database is created automatically on startup and destroyed on shutdown. The H2 console is available at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:url_shortener`, user: `sa`, no password).

**Production (MySQL):**

If you want to use MySQL, create the database and update `application.yml`:

```sql
CREATE DATABASE url_shortener CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'urlshortener'@'localhost' IDENTIFIED BY 'your-password';
GRANT ALL PRIVILEGES ON url_shortener.* TO 'urlshortener'@'localhost';
FLUSH PRIVILEGES;
```

Then update the datasource section in `application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/url_shortener?useSSL=false&serverTimezone=UTC
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: urlshortener
    password: your-password
```

Flyway will automatically run the migration scripts in `src/main/resources/db/migration/` to create the schema.

### 3. Run the Application

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

### 4. Verify

```bash
curl http://localhost:8080/api/v1/short-urls/config
# Expected: {"anonymousTtlHours":1}
```

### 5. Default Admin Credentials

The `DataSeeder` creates an admin user on first startup:

| Username | Password    |
|----------|-------------|
| `admin`  | `admin123`  |

> The password is stored as `BCrypt(SHA-256("admin123"))`. The frontend hashes the password with SHA-256 before sending it. If calling the API directly, you must send the SHA-256 hex digest of the password:
> ```bash
> # SHA-256 of "admin123"
> echo -n "admin123" | sha256sum
> # 240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9
> ```

## Configuration Reference

All configuration is in `src/main/resources/application.yml`:

| Property                           | Purpose                                   | Default                                | Required |
|------------------------------------|-------------------------------------------|----------------------------------------|----------|
| `spring.datasource.url`           | JDBC connection string                    | `jdbc:h2:mem:url_shortener`            | Yes      |
| `spring.datasource.username`      | Database username                         | `sa`                                   | Yes      |
| `spring.datasource.password`      | Database password                         | _(empty)_                              | Yes      |
| `server.port`                     | HTTP server port                          | `8080`                                 | No       |
| `app.base-url`                    | Base URL for generated short links        | `http://localhost:8080/`               | No       |
| `app.url.anonymous-ttl-hours`     | TTL in hours for anonymous URLs           | `1`                                    | No       |
| `app.jwt.secret`                  | HMAC signing key for JWTs (min 32 chars)  | _(dev placeholder — change in prod!)_  | Yes      |
| `app.jwt.expiration-ms`           | JWT token lifetime in milliseconds        | `86400000` (24 hours)                  | No       |
| `app.safe-browsing.api-key`       | Google Safe Browsing API key              | _(empty — feature disabled)_           | No       |
| `spring.flyway.enabled`           | Enable Flyway migrations                  | `true`                                 | No       |
| `spring.jpa.hibernate.ddl-auto`   | Hibernate schema management mode          | `validate`                             | No       |

> **Security:** Change `app.jwt.secret` to a strong random string (32+ characters) before deploying to production. Never commit real secrets.

## API Documentation

### Authentication

| Method | Endpoint               | Description                | Auth Required |
|--------|------------------------|----------------------------|---------------|
| POST   | `/api/v1/auth/login`   | Authenticate and get JWT   | No            |
| POST   | `/api/v1/auth/register`| Register a new user        | No            |

**POST /api/v1/auth/login**

```json
// Request
{ "username": "admin", "password": "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9" }

// Response (200)
{ "token": "eyJhbG...", "username": "admin", "role": "ADMIN" }
```

| Status | Condition                |
|--------|--------------------------|
| 200    | Successful login         |
| 401    | Invalid credentials      |
| 400    | Validation failed        |

**POST /api/v1/auth/register**

```json
// Request
{ "username": "john", "password": "a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3" }

// Response (201)
{ "token": "eyJhbG...", "username": "john", "role": "USER" }
```

| Status | Condition                |
|--------|--------------------------|
| 201    | User created             |
| 409    | Username already taken   |
| 400    | Validation failed        |

**Validation rules:** username: 3-50 chars, not blank. password: 6-100 chars, not blank (receives the SHA-256 hex digest from the client, which is 64 chars).

### URL Shortening

| Method | Endpoint                       | Description                     | Auth Required   |
|--------|--------------------------------|---------------------------------|-----------------|
| POST   | `/api/v1/short-urls`           | Create a short URL              | No              |
| GET    | `/api/v1/short-urls`           | List current user's URLs        | Yes (any role)  |
| GET    | `/api/v1/short-urls/config`    | Get anonymous TTL configuration | No              |
| GET    | `/{shortCode}`                 | Redirect to original URL        | No              |

**POST /api/v1/short-urls**

```json
// Request
{ "longUrl": "https://www.example.com/very/long/path" }

// Response (201)
{
  "id": 1,
  "shortCode": "aB91xZ",
  "shortUrl": "http://localhost:8080/aB91xZ",
  "originalUrl": "https://www.example.com/very/long/path",
  "createdAt": "2024-01-15T10:30:00",
  "expiresAt": "2024-01-15T11:30:00"
}
```

| Status | Condition                                      |
|--------|-------------------------------------------------|
| 201    | Short URL created                               |
| 400    | Invalid or blank URL, non-HTTP(S) scheme        |
| 403    | URL blocked by domain blocklist or Safe Browsing|

**GET /{shortCode}** — returns `302 Found` with `Location` header pointing to the original URL. Increments the click counter. Returns `404` if the code does not exist or the URL has expired.

**GET /api/v1/short-urls/config**

```json
// Response (200)
{ "anonymousTtlHours": 1 }
```

### Admin - Dashboard

| Method | Endpoint                     | Description                 | Auth Required |
|--------|------------------------------|-----------------------------|---------------|
| GET    | `/api/v1/admin/dashboard`    | Get dashboard statistics    | ADMIN         |

```json
// Response (200)
{
  "totalUrls": 42,
  "topUrls": [
    { "shortCode": "aB91xZ", "shortUrl": "http://localhost:8080/aB91xZ", "originalUrl": "https://example.com", "clickCount": 150 }
  ]
}
```

### Admin - Blocked Domains

| Method | Endpoint                            | Description              | Auth Required |
|--------|-------------------------------------|--------------------------|---------------|
| GET    | `/api/v1/admin/blocked-domains`     | List all blocked domains | ADMIN         |
| POST   | `/api/v1/admin/blocked-domains`     | Add a blocked pattern    | ADMIN         |
| DELETE | `/api/v1/admin/blocked-domains/{id}`| Remove a blocked pattern | ADMIN         |

**POST /api/v1/admin/blocked-domains**

```json
// Request
{ "pattern": "malware-site.com", "reason": "Known malware distributor" }

// Response (201)
{ "id": 8, "pattern": "malware-site.com", "reason": "Known malware distributor", "createdAt": "2024-01-15T12:00:00" }
```

| Status | Condition              |
|--------|------------------------|
| 201    | Pattern added          |
| 409    | Pattern already exists |
| 400    | Validation failed      |
| 403    | Not an ADMIN user      |

## Database Schema

Managed by Flyway migrations in `src/main/resources/db/migration/`.

```mermaid
erDiagram
    SHORT_URLS {
        BIGINT id PK
        VARCHAR short_code UK "NOT NULL, unique"
        TEXT original_url "NOT NULL"
        TIMESTAMP created_at "NOT NULL"
        TIMESTAMP expires_at "nullable"
        BIGINT click_count "NOT NULL, default 0"
        VARCHAR created_by "nullable, null = anonymous"
    }

    USERS {
        BIGINT id PK
        VARCHAR username UK "NOT NULL, unique"
        VARCHAR password "NOT NULL, BCrypt hash"
        VARCHAR role "NOT NULL, USER or ADMIN"
        TIMESTAMP created_at "NOT NULL"
    }

    BLOCKED_DOMAINS {
        BIGINT id PK
        VARCHAR pattern UK "NOT NULL, unique"
        VARCHAR reason "NOT NULL"
        TIMESTAMP created_at "NOT NULL"
    }
```

- **short_urls.short_code** has a unique constraint. The index on this column enables O(1) lookups for redirect operations.
- **short_urls.created_by** is `null` for anonymous URLs and the username string for authenticated users. It is not a foreign key.
- **users.username** has a unique constraint for login lookups.
- **blocked_domains.pattern** has a unique constraint to prevent duplicate entries.

## Authentication and Security

```mermaid
sequenceDiagram
    participant Client
    participant JwtAuthFilter
    participant SecurityConfig
    participant Controller

    Client->>JwtAuthFilter: HTTP request with Authorization: Bearer <token>
    JwtAuthFilter->>JwtAuthFilter: Extract and validate JWT
    alt Valid token
        JwtAuthFilter->>SecurityConfig: Set authentication (username, ROLE_xxx)
        SecurityConfig->>Controller: Allow access based on role
    else No token or invalid
        JwtAuthFilter->>SecurityConfig: No authentication set
        SecurityConfig->>Controller: Allow only public endpoints
    end
```

- **Password flow:** Client sends `SHA-256(plaintext)` -> Server stores `BCrypt(SHA-256(plaintext))`. This prevents plaintext passwords from traversing the network.
- **JWT tokens** are signed with HS384 (HMAC-SHA384) and contain `sub` (username) and `role` claims.
- **CORS** is configured to allow requests from `localhost:4200`, `localhost:4201`, and `localhost:4202`.
- **CSRF** is disabled (stateless API with JWT).
- **H2 Console** is accessible at `/h2-console` with frame options set to `sameOrigin`.

## Request Lifecycle

### Creating a Short URL

```mermaid
sequenceDiagram
    participant Client
    participant ShortUrlController
    participant ShortUrlService
    participant UrlSafetyService
    participant ShortCodeGenerator
    participant ShortUrlRepository
    participant Database

    Client->>ShortUrlController: POST /api/v1/short-urls {longUrl}
    ShortUrlController->>ShortUrlService: createShortUrl(request, username)
    ShortUrlService->>ShortUrlService: validateUrl(longUrl) - check HTTP(S) scheme
    ShortUrlService->>UrlSafetyService: checkUrl(longUrl)
    UrlSafetyService->>UrlSafetyService: Check against blocked domain patterns
    UrlSafetyService->>UrlSafetyService: Check Google Safe Browsing (if API key set)
    ShortUrlService->>ShortCodeGenerator: generate() - 6-char SecureRandom code
    ShortUrlService->>ShortUrlRepository: existsByShortCode(code) - collision check
    alt Collision
        ShortUrlService->>ShortCodeGenerator: Retry (up to 5 times)
    end
    ShortUrlService->>ShortUrlRepository: save(ShortUrl entity)
    ShortUrlRepository->>Database: INSERT
    ShortUrlService-->>ShortUrlController: ShortUrlResponse
    ShortUrlController-->>Client: 201 Created + JSON response
```

### Redirecting via Short Code

```mermaid
sequenceDiagram
    participant Browser
    participant UrlRedirectController
    participant ShortUrlService
    participant ShortUrlRepository
    participant Database

    Browser->>UrlRedirectController: GET /aB91xZ
    UrlRedirectController->>ShortUrlService: getOriginalUrl("aB91xZ")
    ShortUrlService->>ShortUrlRepository: findByShortCode("aB91xZ")
    ShortUrlRepository->>Database: SELECT
    ShortUrlService->>ShortUrlService: Check if expired
    ShortUrlService->>ShortUrlService: Increment click count
    ShortUrlService->>ShortUrlRepository: save(updated entity)
    ShortUrlService-->>UrlRedirectController: original URL string
    UrlRedirectController-->>Browser: 302 Found + Location header
    Browser->>Browser: Navigate to original URL
```

## Testing

The project has 19 unit/integration tests across 4 test classes.

### Run All Tests

```bash
mvn test
```

### Test Classes

| Class                        | Tests | What It Covers                                           |
|------------------------------|-------|----------------------------------------------------------|
| `ShortUrlServiceTest`        | 7     | URL validation, code generation, expiration, click count |
| `UrlSafetyServiceTest`       | 6     | Blocked domain matching, Safe Browsing integration       |
| `ShortUrlControllerTest`     | 3     | POST creation, validation errors, auth requirements      |
| `UrlRedirectControllerTest`  | 3     | Redirect responses, 404 for missing codes                |

Tests use Mockito for unit tests and `@WebMvcTest` with `MockMvc` for controller integration tests. The test context uses H2 in-memory by default.

## Troubleshooting

| Problem                                    | Solution                                                                                      |
|--------------------------------------------|-----------------------------------------------------------------------------------------------|
| `class, interface, or enum expected` errors | Java records require JDK 17+. Set `JAVA_HOME` to JDK 17 before running Maven.               |
| Port 8080 already in use                   | Kill the existing process: `lsof -i :8080` (Linux/Mac) or `netstat -ano \| findstr :8080` (Windows), then kill the PID. |
| 401 on login with correct password         | The API expects the SHA-256 hash of the password, not plaintext. See [Default Admin Credentials](#5-default-admin-credentials). |
| 403 on admin endpoints                     | Only users with the `ADMIN` role can access `/api/v1/admin/**`. The default admin user is `admin`. |
| CORS errors from frontend                  | The API allows origins `localhost:4200`, `4201`, `4202`. If your frontend runs on a different port, update `SecurityConfig.java`. |
| Flyway migration errors after schema change| If you modified an existing migration file, delete the H2 database (restart the app) or run `mvn flyway:clean` for persistent databases. Never edit already-applied migrations; create a new `V4__...sql` file instead. |
| H2 console not accessible                  | Navigate to `http://localhost:8080/h2-console`. Use JDBC URL `jdbc:h2:mem:url_shortener`, username `sa`, empty password. |

## Future Improvements

These features are **not currently implemented**:

- **Custom short codes** — let users choose their own aliases
- **QR code generation** — generate QR codes for short URLs
- **URL analytics** — click-through rates, geographic data, referrer tracking
- **Rate limiting** — prevent abuse of the shortening endpoint
- **Pagination** — paginate URL listings for users with many URLs
- **Email verification** — verify user email addresses during registration
- **Password reset** — forgot-password flow
- **API key authentication** — for programmatic access without username/password
- **Docker support** — Dockerfile and docker-compose for containerized deployment
- **Production database config** — externalized configuration via environment variables or Spring profiles

# Nayan Eye Care Backend

![CI](https://github.com/nayaneyecare/nayan-backend/actions/workflows/ci.yml/badge.svg)

Multi-tenant optical retail management system built with Spring Boot 3.2 and Java 17.

## Tech Stack

- **Framework:** Spring Boot 3.2, Spring Security 6, Spring Data JPA
- **Database:** MySQL 8.0 with Flyway migrations
- **Auth:** JWT (access + refresh tokens) with BCrypt password hashing
- **Rate Limiting:** Bucket4j with Caffeine cache
- **Encryption:** AES-256-GCM for sensitive data at rest
- **Monitoring:** Spring Actuator, Micrometer metrics
- **Docs:** SpringDoc OpenAPI (Swagger UI)
- **Logging:** Logstash JSON encoder with correlation IDs
- **Containerization:** Docker + Docker Compose

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                   React Frontend                      │
└──────────────────────┬──────────────────────────────┘
                       │ HTTPS + JWT
┌──────────────────────▼──────────────────────────────┐
│              Spring Boot Backend                      │
│  ┌─────────┐  ┌──────────┐  ┌───────────────────┐  │
│  │ Filters │→ │Controllers│→ │    Services        │  │
│  │(Rate/JWT)│  │  (REST)  │  │(Business Logic)   │  │
│  └─────────┘  └──────────┘  └────────┬──────────┘  │
│                                       │              │
│  ┌────────────────────────────────────▼──────────┐  │
│  │           Repositories (JPA)                   │  │
│  └────────────────────────────────────┬──────────┘  │
└───────────────────────────────────────┼─────────────┘
                                        │
                       ┌────────────────▼────────────┐
                       │     MySQL (per-tenant       │
                       │     row-level isolation)    │
                       └─────────────────────────────┘
```

## Multi-Tenancy

Each supplier gets a unique 10-character alphanumeric key. All data is filtered
by this key at the repository level, ensuring complete data isolation between tenants.
Admins bypass tenant filtering for global visibility.

## Security Features

- JWT access tokens (24h) + refresh token rotation (7d)
- Admin dual-password authentication
- AES-256-GCM encryption at rest with key rotation
- IP-based rate limiting (5/min login, 100/min API)
- Tamper-evident audit log (SHA-256 hash chain)
- Structured security event logging (JSON)
- CORS restricted to configured origins
- BCrypt password hashing (cost factor 10)

## Quick Start

### Prerequisites
- Java 17+
- MySQL 8.0+
- Maven 3.9+

### Local Development

```bash
# 1. Clone and enter project
git clone <repo-url>
cd nayanworking-main

# 2. Create MySQL database
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS \`nayan-db\`;"

# 3. Run with dev profile
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Docker

```bash
# Start full stack (app + MySQL + Redis)
docker-compose up -d

# View logs
docker-compose logs -f app
```

### Environment Variables

| Variable | Description | Default (dev) |
|----------|-------------|---------------|
| `DB_URL` | JDBC connection string | `jdbc:mysql://localhost:3306/nayan-db...` |
| `DB_USERNAME` | Database username | `root` |
| `DB_PASSWORD` | Database password | `root` |
| `JWT_SECRET` | JWT signing key (min 64 chars) | dev default |
| `JWT_EXPIRATION` | Access token TTL (ms) | `86400000` (24h) |
| `JWT_REFRESH_EXPIRATION` | Refresh token TTL (ms) | `604800000` (7d) |
| `ENCRYPTION_KEY` | AES-256 key (exactly 32 chars) | dev default |
| `CORS_ALLOWED_ORIGINS` | Comma-separated origins | `http://localhost:5173` |

## API Documentation

When running in dev/staging, Swagger UI is available at:
```
http://localhost:8080/swagger-ui.html
```

## Running Tests

```bash
mvn test
```

## Project Structure

```
src/main/java/com/nayaneyecare/
├── config/          # Security, filters, async, OpenAPI config
├── controller/      # REST API endpoints
├── dto/             # Request/response data transfer objects
├── entity/          # JPA entities (database models)
├── repository/      # Spring Data JPA repositories
├── service/         # Business logic layer
└── util/            # JWT, encryption, security utilities
```

## License

Proprietary — All rights reserved.

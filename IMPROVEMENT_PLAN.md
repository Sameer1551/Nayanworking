# Nayan Eye Care Backend — Production Hardening Plan

## Goal: Take the project from 6.8/10 to 10/10

This plan is organized into 10 phases, ordered by priority (critical fixes first, polish last).
Each phase lists specific tasks, files to create/modify, and acceptance criteria.

---

## Phase 1: Security Hardening (Critical — Week 1)

### 1.1 Externalize All Secrets
- **Problem:** JWT secret, DB credentials, encryption keys are hardcoded in `application.properties`
- **Fix:**
  - Create `application-dev.properties` and `application-prod.properties` profiles
  - Move all secrets to environment variables: `${JWT_SECRET}`, `${DB_PASSWORD}`, `${ENCRYPTION_KEY}`
  - Update `.env.example` with all required variables
  - Add `application.properties` to reference env vars with safe defaults for dev only
- **Files:** `application.properties`, `application-dev.properties`, `application-prod.properties`, `.env.example`

### 1.2 Fix CORS Configuration
- **Problem:** `allowedOriginPatterns(List.of("*"))` with `allowCredentials(true)` is insecure
- **Fix:**
  - Read allowed origins from `app.cors.allowed-origins` property (comma-separated)
  - Default to `http://localhost:5173` in dev, require explicit config in prod
  - Reject requests from unlisted origins
- **Files:** `SecurityConfig.java`

### 1.3 Fix AES Encryption Mode
- **Problem:** `AttributeEncryptor` uses ECB mode (deterministic, leaks patterns)
- **Fix:**
  - Switch to `AES/GCM/NoPadding` with random IV prepended to ciphertext
  - Add migration logic: detect old ECB-encrypted data, re-encrypt with GCM on read
  - Ensure key must be exactly 32 bytes (AES-256)
- **Files:** `AttributeEncryptor.java`

### 1.4 Wire Refresh Token into Logout
- **Problem:** `/logout` endpoint is a no-op; `RefreshTokenService` exists but isn't used
- **Fix:**
  - Accept refresh token in logout request body
  - Call `refreshTokenService.revokeAllUserTokens(email)` on logout
  - Add `/api/auth/refresh` endpoint that performs token rotation
  - Return new access token + new refresh token on rotation
- **Files:** `AuthController.java`, `AuthService.java`

### 1.5 Remove SecurityTestController from Production
- **Problem:** Exposes all request headers publicly
- **Fix:**
  - Annotate with `@Profile("dev")` so it's only available in development
- **Files:** `SecurityTestController.java`

### 1.6 JWT Secret Minimum Length Validation
- **Problem:** Weak secrets could be configured
- **Fix:**
  - Add startup validation in `JwtUtils` — fail fast if secret < 64 characters
  - Log a WARN if running with the default dev secret
- **Files:** `JwtUtils.java`

---

## Phase 2: Global Error Handling & API Consistency (Week 1-2)

### 2.1 Create Global Exception Handler
- **Fix:**
  - Create `@ControllerAdvice` class `GlobalExceptionHandler`
  - Handle: `MethodArgumentNotValidException`, `ConstraintViolationException`, `AccessDeniedException`, `IllegalStateException`, `EntityNotFoundException`, generic `Exception`
  - Return consistent `ErrorResponse` DTO with: `error`, `message`, `timestamp`, `path`
  - Log all 5xx errors with correlation ID
- **Files:** `config/GlobalExceptionHandler.java`, update `ErrorResponse.java`

### 2.2 Standardize API Response Format
- **Fix:**
  - Create `ApiResponse<T>` wrapper: `{ success, data, error, timestamp }`
  - Gradually migrate controllers to use it (start with `AuthController`, `AdminController`)
  - Ensure all error responses use `ErrorResponse` consistently
- **Files:** `dto/ApiResponse.java`, all controllers (incremental)

### 2.3 Add Request Validation
- **Fix:**
  - Add `@Valid` annotation to all `@RequestBody` parameters
  - Create proper request DTOs for `InventoryController` (don't accept raw entities)
  - Add `@NotNull`, `@Size`, `@Pattern` constraints to all DTOs
- **Files:** `dto/CreateInventoryItemRequest.java`, `dto/UpdateInventoryItemRequest.java`, `InventoryController.java`

---

## Phase 3: Pagination & Query Optimization (Week 2)

### 3.1 Add Pagination to All List Endpoints
- **Fix:**
  - Add `Pageable` parameter to all `findAll`-style repository methods
  - Return `Page<T>` or a custom `PaginatedResponse<T>` DTO
  - Default: `page=0, size=20, sort=createdAt,desc`
  - Endpoints affected: `/api/inventory`, `/api/billing-records`, `/api/purchases`, `/api/customers`, `/api/admin/suppliers`
- **Files:** All repositories, all services, all controllers

### 3.2 Add Database Indexes
- **Fix:**
  - Add composite indexes for common query patterns:
    - `inventory_items(unique_key, product_code)`
    - `billing_records(unique_key, bill_date)`
    - `purchases(unique_key, purchase_date)`
    - `customers(unique_key, mobile_no)`
  - Create Flyway migration `V4__add_performance_indexes.sql`
- **Files:** `src/main/resources/db/migration/V4__add_performance_indexes.sql`

### 3.3 Fix N+1 Query Problems
- **Fix:**
  - Add `@EntityGraph` or `JOIN FETCH` for `BillingRecord.products` relationship
  - Use `@BatchSize(size = 50)` on lazy collections
  - Profile with `spring.jpa.show-sql=true` and eliminate redundant queries
- **Files:** `BillingRecordRepository.java`, entity annotations

### 3.4 Refactor InventoryItemService Memory Usage
- **Problem:** `buildInventoryContext()` loads ALL data into memory
- **Fix:**
  - For list views: compute lightweight summaries using aggregate queries (COUNT, SUM)
  - For single-item detail view: load context only for that specific product code
  - Add `findByProductCodeAndUniqueKey` queries to Purchase/BillingRecord repositories
  - Consider materialized view or scheduled pre-computation for dashboard
- **Files:** `InventoryItemService.java`, new repository query methods

---

## Phase 4: Caching & Performance (Week 2-3)

### 4.1 Add Spring Cache
- **Fix:**
  - Add `spring-boot-starter-cache` dependency
  - Add `@EnableCaching` to main application class
  - Cache dashboard data with TTL of 5 minutes: `@Cacheable("dashboard")`
  - Cache inventory item views with eviction on write: `@CacheEvict`
  - Start with simple `ConcurrentMapCacheManager`, document Redis upgrade path
- **Files:** `pom.xml`, `NayanBackendApplication.java`, `CacheConfig.java`, `DashboardService.java`

### 4.2 Rate Limiter Bucket Eviction
- **Problem:** `ConcurrentHashMap` of buckets grows unbounded
- **Fix:**
  - Replace with Caffeine cache with TTL of 10 minutes and max size of 10,000
  - Add `com.github.ben-manes.caffeine:caffeine` dependency
  - Document Redis-based rate limiting for multi-instance deployment
- **Files:** `pom.xml`, `RateLimitingFilter.java`

### 4.3 Async Configuration
- **Fix:**
  - Create `AsyncConfig` with custom thread pool (core=4, max=20, queue=100)
  - Add `@EnableAsync` annotation
  - Use the custom executor for dashboard computations
- **Files:** `config/AsyncConfig.java`

---

## Phase 5: Code Quality & Refactoring (Week 3)

### 5.1 Switch to Constructor Injection
- **Fix:**
  - Replace all `@Autowired` field injection with constructor injection
  - Use `final` fields for immutability
  - Priority files: `AuthService`, `InventoryItemService`, `DashboardService`, all controllers
- **Files:** All service and controller classes (~30 files)

### 5.2 Decompose InventoryItemService
- **Problem:** 900+ line God class
- **Fix:**
  - Extract `InventoryViewService` — handles DTO transformation and movement building
  - Extract `InventoryStockService` — handles stock add/remove/update operations
  - Extract `InventoryCleanupService` — handles orphan cleanup
  - Keep `InventoryItemService` as a thin facade
- **Files:** New service classes, update `InventoryController.java`

### 5.3 Extract Auth Strategy Pattern
- **Problem:** `AuthService` has deeply nested login logic for 3 user types
- **Fix:**
  - Create `AuthStrategy` interface with `login()` and `signup()` methods
  - Implement `SupplierAuthStrategy`, `CustomerAuthStrategy`, `AdminAuthStrategy`
  - `AuthService` delegates to the appropriate strategy based on `userType`
- **Files:** `service/auth/AuthStrategy.java`, `service/auth/SupplierAuthStrategy.java`, etc.

### 5.4 Eliminate Magic Strings
- **Fix:**
  - Create `Constants.java` with: `GLOBAL_ADMIN_ACCESS`, `GLOBAL_ADMIN`, `DEFAULT_BRANCH`, etc.
  - Create `AuditActions.java` enum: `LOGIN_SUCCESS`, `LOGIN_FAILED`, `LOGOUT`, `SUPPLIER_CREATED`, etc.
  - Replace all hardcoded strings with constants
- **Files:** `util/Constants.java`, `util/AuditActions.java`, all referencing files

### 5.5 Add Lombok (Optional but Recommended)
- **Fix:**
  - Add Lombok dependency to `pom.xml`
  - Annotate entities with `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`
  - Annotate DTOs with `@Data` or `@Value` (for immutable DTOs)
  - Reduces entity boilerplate by ~60%
- **Files:** `pom.xml`, all entity and DTO classes

---

## Phase 6: Testing (Week 3-4)

### 6.1 Unit Tests — Service Layer
- **Fix:**
  - Create `src/test/java/com/nayaneyecare/service/` package
  - Test `AuthService`: signup validation, login flows, password matching
  - Test `InventoryItemService`: CRUD operations, data isolation enforcement
  - Test `AuditLogService`: hash chain computation, tamper detection
  - Test `RefreshTokenService`: creation, rotation, revocation
  - Test `UniqueKeyService`: generation, collision handling
  - Target: 80%+ line coverage on service layer
- **Files:** `AuthServiceTest.java`, `InventoryItemServiceTest.java`, `AuditLogServiceTest.java`, etc.

### 6.2 Unit Tests — Utility Layer
- **Fix:**
  - Test `JwtUtils`: token generation, claim extraction, expiry, validation
  - Test `SecurityUtils`: supplier key extraction, admin detection
  - Test `AttributeEncryptor`: encrypt/decrypt round-trip, key rotation fallback
  - Test `UniqueKeyGenerator`: format validation, uniqueness
- **Files:** `JwtUtilsTest.java`, `SecurityUtilsTest.java`, `AttributeEncryptorTest.java`

### 6.3 Integration Tests — Controller Layer
- **Fix:**
  - Use `@SpringBootTest` + `@AutoConfigureMockMvc`
  - Use H2 in-memory database for test profile
  - Test `AuthController`: signup, login, token validation, profile
  - Test `InventoryController`: CRUD with auth, data isolation between tenants
  - Test `AdminController`: admin-only access, supplier management
  - Test rate limiting: verify 429 after threshold
- **Files:** `AuthControllerIntegrationTest.java`, `InventoryControllerIntegrationTest.java`, `application-test.properties`

### 6.4 Security Tests
- **Fix:**
  - Test that Supplier A cannot access Supplier B's data
  - Test that unauthenticated requests get 401
  - Test that non-admin users get 403 on admin endpoints
  - Test JWT expiry handling
  - Test rate limiting triggers at correct thresholds
- **Files:** `SecurityIntegrationTest.java`, `RateLimitingTest.java`

---

## Phase 7: Observability & Monitoring (Week 4)

### 7.1 Add Spring Actuator
- **Fix:**
  - Add `spring-boot-starter-actuator` dependency
  - Expose: `/actuator/health`, `/actuator/info`, `/actuator/metrics`, `/actuator/prometheus`
  - Secure actuator endpoints (only accessible internally or with admin role)
  - Add custom health indicators: database connectivity, audit chain integrity
- **Files:** `pom.xml`, `application.properties`, `config/ActuatorSecurityConfig.java`

### 7.2 Add Request Correlation IDs
- **Fix:**
  - Create `CorrelationIdFilter` that generates/extracts `X-Correlation-ID` header
  - Add to MDC (Mapped Diagnostic Context) for all log statements
  - Include in all error responses
  - Propagate to async threads
- **Files:** `config/CorrelationIdFilter.java`, `logback-spring.xml`

### 7.3 Structured Application Logging
- **Fix:**
  - Add JSON logging for all application logs (not just security)
  - Include: timestamp, level, correlationId, userId, supplierKey, class, message
  - Separate log files: `app.json`, `security.json`, `audit.json`
  - Add log rotation (30 days retention, 100MB max per file)
- **Files:** `logback-spring.xml`

### 7.4 Add Metrics
- **Fix:**
  - Add Micrometer metrics for:
    - Request count by endpoint and status code
    - Authentication success/failure rate
    - Rate limit trigger count
    - Inventory operations count
    - Dashboard computation time
  - Use `@Timed` annotation on key service methods
- **Files:** `config/MetricsConfig.java`, service annotations

---

## Phase 8: API Documentation (Week 4)

### 8.1 Add OpenAPI/Swagger
- **Fix:**
  - Add `springdoc-openapi-starter-webmvc-ui` dependency (version 2.3.0)
  - Annotate controllers with `@Tag`, `@Operation`, `@ApiResponse`
  - Annotate DTOs with `@Schema` for field descriptions
  - Configure security scheme (Bearer JWT) in OpenAPI config
  - Swagger UI available at `/swagger-ui.html` (dev profile only)
- **Files:** `pom.xml`, `config/OpenApiConfig.java`, all controllers and DTOs

### 8.2 Create API Documentation
- **Fix:**
  - Write `API.md` with:
    - Authentication flow (signup → login → refresh → logout)
    - Multi-tenancy explanation
    - Rate limiting rules
    - Error response format
    - Endpoint catalog with examples
- **Files:** `API.md`

---

## Phase 9: DevOps & Deployment Readiness (Week 5)

### 9.1 Dockerize the Application
- **Fix:**
  - Create multi-stage `Dockerfile` (build with Maven, run with JRE 17)
  - Create `docker-compose.yml` with: app, MySQL, Redis (for future cache)
  - Add health check in Docker
  - Optimize image size (use `eclipse-temurin:17-jre-alpine`)
- **Files:** `Dockerfile`, `docker-compose.yml`, `.dockerignore`

### 9.2 CI/CD Pipeline
- **Fix:**
  - Create GitHub Actions workflow:
    - On PR: build, test, lint
    - On merge to main: build, test, create Docker image, push to registry
  - Add build badge to README
  - Fail pipeline if test coverage < 70%
- **Files:** `.github/workflows/ci.yml`, `.github/workflows/cd.yml`

### 9.3 Database Migration Strategy
- **Fix:**
  - Remove `spring.jpa.hibernate.ddl-auto=update` from production
  - Ensure all schema changes go through Flyway migrations
  - Add `V4__add_performance_indexes.sql`
  - Add `V5__add_missing_constraints.sql`
  - Set `ddl-auto=validate` in prod (fail fast if schema doesn't match)
- **Files:** `application-prod.properties`, migration SQL files

### 9.4 Environment Configuration
- **Fix:**
  - Create three profiles: `dev`, `staging`, `prod`
  - Dev: H2/MySQL local, debug logging, Swagger enabled
  - Staging: MySQL remote, info logging, Swagger enabled
  - Prod: MySQL remote, warn logging, Swagger disabled, actuator secured
- **Files:** `application-dev.properties`, `application-staging.properties`, `application-prod.properties`

---

## Phase 10: Advanced Features & Polish (Week 5-6)

### 10.1 Add Spring Actuator Health Checks
- **Fix:**
  - Custom `AuditChainHealthIndicator` — verifies hash chain integrity
  - Custom `RateLimiterHealthIndicator` — reports bucket count and memory usage
  - Database health (auto-included with Actuator)
- **Files:** `health/AuditChainHealthIndicator.java`, `health/RateLimiterHealthIndicator.java`

### 10.2 Add Event-Driven Audit Logging
- **Fix:**
  - Use Spring `ApplicationEventPublisher` for audit events
  - Create `AuditEvent` record and `AuditEventListener`
  - Decouple audit logging from business logic (currently inline calls)
  - Process audit events asynchronously to avoid blocking business operations
- **Files:** `event/AuditEvent.java`, `event/AuditEventListener.java`

### 10.3 Add Data Export
- **Fix:**
  - Add CSV/Excel export for: inventory, billing records, purchase history
  - Use Apache POI for Excel generation
  - Stream large exports (don't buffer entire file in memory)
  - Add `/api/inventory/export?format=csv` endpoint
- **Files:** `pom.xml`, `service/ExportService.java`, `controller/ExportController.java`

### 10.4 Add Soft Delete
- **Fix:**
  - Add `@SQLDelete` and `@Where(clause = "deleted = false")` to key entities
  - Add `deleted` and `deletedAt` columns
  - Flyway migration for new columns
  - Admin can view/restore soft-deleted records
- **Files:** Entity classes, migration SQL, `AdminController.java`

### 10.5 README & Documentation
- **Fix:**
  - Comprehensive `README.md` with:
    - Project overview and architecture diagram
    - Tech stack
    - Setup instructions (local, Docker)
    - Environment variables reference
    - API documentation link
    - Security features summary
    - Contributing guidelines
- **Files:** `README.md`, `ARCHITECTURE.md`, `SECURITY.md`

---

## Priority Execution Order

| Week | Phases | Impact |
|------|--------|--------|
| 1 | Phase 1 (Security) + Phase 2 (Error Handling) | Fixes critical vulnerabilities |
| 2 | Phase 3 (Pagination) + Phase 4 (Caching) | Fixes scalability time bombs |
| 3 | Phase 5 (Code Quality) + Phase 6 starts (Testing) | Maintainability + confidence |
| 4 | Phase 6 continues + Phase 7 (Observability) + Phase 8 (Docs) | Production visibility |
| 5 | Phase 9 (DevOps) + Phase 10 (Polish) | Deployment readiness |

---

## Expected Final Scores After Completion

| Category | Before | After |
|----------|--------|-------|
| Architecture | 7.0 | 9.5 |
| Security | 7.5 | 9.5 |
| Scalability | 5.5 | 9.0 |
| Code Quality | 6.5 | 9.5 |
| Real-World Applicability | 7.5 | 9.5 |
| Industry Readiness | 5.0 | 9.5 |
| **Overall** | **6.8** | **9.5** |

*Note: A true 10/10 requires production traffic validation, load testing results, and security penetration testing — things that can only be verified in a live environment.*

---

## Quick Wins (Can Do Today)

1. ✅ Add `@Profile("dev")` to `SecurityTestController`
2. ✅ Externalize JWT secret to env var
3. ✅ Fix CORS to read from property
4. ✅ Add `@ControllerAdvice` global exception handler
5. ✅ Add `spring-boot-starter-actuator` dependency
6. ✅ Set `ddl-auto=validate` in prod profile
7. ✅ Add `@Valid` to controller request bodies
8. ✅ Add Swagger dependency and basic config

---

## Files to Create (New)

```
src/main/java/com/nayaneyecare/
├── config/
│   ├── GlobalExceptionHandler.java
│   ├── AsyncConfig.java
│   ├── CacheConfig.java
│   ├── OpenApiConfig.java
│   ├── ActuatorSecurityConfig.java
│   └── CorrelationIdFilter.java
├── dto/
│   ├── ApiResponse.java
│   ├── CreateInventoryItemRequest.java
│   ├── UpdateInventoryItemRequest.java
│   └── PaginatedResponse.java
├── event/
│   ├── AuditEvent.java
│   └── AuditEventListener.java
├── health/
│   ├── AuditChainHealthIndicator.java
│   └── RateLimiterHealthIndicator.java
├── service/
│   ├── InventoryViewService.java
│   ├── InventoryStockService.java
│   ├── InventoryCleanupService.java
│   ├── ExportService.java
│   └── auth/
│       ├── AuthStrategy.java
│       ├── SupplierAuthStrategy.java
│       ├── CustomerAuthStrategy.java
│       └── AdminAuthStrategy.java
├── controller/
│   └── ExportController.java
└── util/
    ├── Constants.java
    └── AuditActions.java

src/test/java/com/nayaneyecare/
├── service/
│   ├── AuthServiceTest.java
│   ├── InventoryItemServiceTest.java
│   ├── AuditLogServiceTest.java
│   ├── RefreshTokenServiceTest.java
│   └── UniqueKeyServiceTest.java
├── util/
│   ├── JwtUtilsTest.java
│   ├── SecurityUtilsTest.java
│   └── AttributeEncryptorTest.java
├── controller/
│   ├── AuthControllerIntegrationTest.java
│   ├── InventoryControllerIntegrationTest.java
│   └── AdminControllerIntegrationTest.java
└── security/
    ├── SecurityIntegrationTest.java
    └── RateLimitingTest.java

src/main/resources/
├── application-dev.properties
├── application-staging.properties
├── application-prod.properties
├── application-test.properties
└── db/migration/
    ├── V4__add_performance_indexes.sql
    └── V5__add_missing_constraints.sql

Root:
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── README.md
├── ARCHITECTURE.md
├── SECURITY.md
├── API.md
└── .github/workflows/
    ├── ci.yml
    └── cd.yml
```

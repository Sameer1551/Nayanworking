# Architecture

## System Overview

```
┌────────────────────────────────────────────────────────────────┐
│                     Client Layer                                │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐ │
│  │ Supplier App │  │ Customer App │  │    Admin Panel        │ │
│  │  (React/TS)  │  │  (React/TS)  │  │    (React/TS)        │ │
│  └──────┬───────┘  └──────┬───────┘  └──────────┬───────────┘ │
└─────────┼──────────────────┼─────────────────────┼─────────────┘
          │                  │                     │
          └──────────────────┼─────────────────────┘
                             │ REST API (HTTPS + JWT)
┌────────────────────────────▼───────────────────────────────────┐
│                    API Gateway Layer                            │
│  ┌─────────────────┐  ┌──────────────┐  ┌──────────────────┐  │
│  │ CorrelationId   │  │ Rate Limiter │  │  JWT Auth Filter │  │
│  │    Filter       │→ │  (Bucket4j)  │→ │  (Spring Sec)    │  │
│  └─────────────────┘  └──────────────┘  └──────────────────┘  │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Controller Layer                             │
│  AuthController │ InventoryController │ BillingController │ ...│
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Service Layer                                │
│  AuthService │ InventoryItemService │ DashboardService │ ...   │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │ Cross-cutting: AuditLogService, SecurityLogger          │   │
│  └─────────────────────────────────────────────────────────┘   │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Repository Layer (JPA)                       │
│  UserRepo │ InventoryRepo │ BillingRepo │ PurchaseRepo │ ...   │
└────────────────────────────┬───────────────────────────────────┘
                             │
┌────────────────────────────▼───────────────────────────────────┐
│                    Database (MySQL 8.0)                         │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐  │
│  │  users   │ │inventory │ │ billing  │ │  audit_logs      │  │
│  │          │ │  _items  │ │ _records │ │  (hash chain)    │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────────────┘  │
└────────────────────────────────────────────────────────────────┘
```

## Multi-Tenancy Design

### Row-Level Isolation Pattern

Every business entity includes a `unique_key` column (10-char alphanumeric).
This key is:
1. Generated on supplier registration via `UniqueKeyGenerator`
2. Embedded in the JWT token as the `supplierKey` claim
3. Extracted from Spring Security context via `SecurityUtils`
4. Applied as a WHERE clause filter on every query

```
Supplier A (key: ABC1234567) → sees only rows WHERE unique_key = 'ABC1234567'
Supplier B (key: XYZ9876543) → sees only rows WHERE unique_key = 'XYZ9876543'
Admin                        → sees all rows (no filter applied)
```

### Data Flow for Tenant-Scoped Request

```
1. Client sends request with JWT
2. JwtAuthFilter extracts supplierKey from token
3. SupplierKeyAuthenticationToken stored in SecurityContext
4. Controller calls service method
5. Service calls SecurityUtils.getCurrentSupplierKey()
6. Repository query includes unique_key filter
7. Only tenant's data returned
```

## Package Structure

```
com.nayaneyecare/
├── config/              # Spring configuration beans
│   ├── SecurityConfig        # HTTP security, CORS, filter chain
│   ├── JwtAuthFilter         # JWT validation filter
│   ├── RateLimitingFilter    # IP-based rate limiting
│   ├── CorrelationIdFilter   # Request tracing
│   ├── AsyncConfig           # Thread pool for async ops
│   ├── OpenApiConfig         # Swagger/OpenAPI setup
│   └── GlobalExceptionHandler # Centralized error handling
├── controller/          # REST API endpoints (thin layer)
├── dto/                 # Request/response objects
├── entity/              # JPA entities (database models)
├── repository/          # Spring Data JPA interfaces
├── service/             # Business logic
│   ├── AuthService           # Authentication flows
│   ├── InventoryItemService  # Inventory CRUD + views
│   ├── DashboardService      # Analytics (async)
│   ├── AuditLogService       # Tamper-evident logging
│   ├── RefreshTokenService   # Token rotation
│   └── SecurityLogger        # Structured security events
└── util/                # Utilities
    ├── JwtUtils              # Token generation/validation
    ├── SecurityUtils         # Security context helpers
    ├── AttributeEncryptor    # AES-256-GCM encryption
    ├── UniqueKeyGenerator    # Tenant key generation
    ├── Constants             # Application constants
    └── AuditActions          # Audit event types
```

## Key Design Decisions

| Decision | Rationale |
|----------|-----------|
| Stateless JWT | Horizontal scalability, no session storage needed |
| Row-level isolation | Simpler than schema-per-tenant, works with single DB |
| Hash chain audit | Tamper detection without external blockchain |
| AES-GCM over ECB | Authenticated encryption, no pattern leakage |
| Caffeine over Redis | Simpler deployment for single-instance; Redis documented as upgrade path |
| CompletableFuture for dashboard | Non-blocking computation for expensive analytics |
| Flyway migrations | Reproducible schema changes, safe for production |

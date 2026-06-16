# API Documentation

## Base URL
```
http://localhost:8080/api
```

## Authentication Flow

```
1. POST /api/auth/signup     → Create account, receive tokens
2. POST /api/auth/login      → Authenticate, receive access + refresh tokens
3. Use access token in Authorization header for all API calls
4. POST /api/auth/refresh    → Exchange refresh token for new token pair
5. POST /api/auth/logout     → Revoke all refresh tokens
```

## Authentication

All protected endpoints require a Bearer token:
```
Authorization: Bearer <access_token>
```

### POST /api/auth/signup
Create a new customer account.

**Request:**
```json
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "phone": "9876543210",
  "password": "securePassword123",
  "address": "123 Main St",
  "userType": "CUSTOMER",
  "agreeToTerms": true
}
```

**Response (200):**
```json
{
  "token": "eyJhbG...",
  "refreshToken": "uuid-string",
  "type": "Bearer",
  "id": 1,
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "userType": "CUSTOMER"
}
```

### POST /api/auth/login
Authenticate and receive tokens.

**Request:**
```json
{
  "email": "supplier@example.com",
  "password": "password123",
  "userType": "SUPPLIER"
}
```

### POST /api/auth/refresh
Exchange a refresh token for a new access + refresh token pair.

**Request:**
```json
{
  "refreshToken": "old-refresh-token-uuid"
}
```

### POST /api/auth/logout
Revoke all refresh tokens for the authenticated user.

---

## Rate Limiting

| Endpoint | Limit | Window |
|----------|-------|--------|
| `POST /api/auth/login` | 5 requests | 1 minute |
| All other `/api/**` | 100 requests | 1 minute |

**Rate limit exceeded response (429):**
```json
{
  "error": "RATE_LIMITED",
  "message": "Too many requests. Please try again later."
}
```

---

## Error Response Format

All errors follow this structure:
```json
{
  "error": "VALIDATION_ERROR",
  "message": "Product name is required; Quantity must be positive",
  "timestamp": "2024-01-15T10:30:00"
}
```

| HTTP Code | Error Code | Meaning |
|-----------|-----------|---------|
| 400 | VALIDATION_ERROR | Request body validation failed |
| 400 | BAD_REQUEST | Business logic violation |
| 401 | UNAUTHORIZED | Missing or invalid token |
| 403 | ACCESS_DENIED | Insufficient permissions |
| 404 | NOT_FOUND | Resource not found |
| 429 | RATE_LIMITED | Too many requests |
| 500 | INTERNAL_ERROR | Unexpected server error |

---

## Pagination

List endpoints support optional pagination:
```
GET /api/inventory?page=0&size=20
```

| Parameter | Default | Max | Description |
|-----------|---------|-----|-------------|
| `page` | 0 | - | Zero-based page number |
| `size` | 20 | 100 | Items per page |

**Paginated response:**
```json
{
  "content": [...],
  "page": 0,
  "size": 20,
  "totalElements": 150,
  "totalPages": 8,
  "first": true,
  "last": false
}
```

If no pagination params are provided, the full list is returned (backward compatible).

---

## Multi-Tenancy

Every supplier has a unique 10-character key. All data is automatically
filtered by this key. Suppliers can only see their own data.

Admins bypass tenant filtering and see all data globally.

---

## Endpoints

### Inventory (`/api/inventory`)
Requires: `ROLE_SUPPLIER` or `ROLE_ADMIN`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/inventory` | List all items (supports pagination) |
| GET | `/api/inventory/{id}` | Get item by ID |
| GET | `/api/inventory/product-code/{code}` | Get item by product code |
| GET | `/api/inventory/category/{category}` | Filter by category |
| GET | `/api/inventory/search?searchTerm=` | Search items |
| GET | `/api/inventory/low-stock` | Items below minimum stock |
| GET | `/api/inventory/out-of-stock` | Items with zero stock |
| GET | `/api/inventory/expiring?expiryDate=` | Items expiring before date |
| POST | `/api/inventory` | Create new item |
| PUT | `/api/inventory/{id}` | Update item |
| DELETE | `/api/inventory/{id}` | Delete item |
| PUT | `/api/inventory/{id}/add-stock?quantity=` | Add stock |
| PUT | `/api/inventory/{id}/remove-stock?quantity=` | Remove stock |

### Billing (`/api/billing-records`)
Requires: Authentication

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/billing-records` | List all records (supports pagination) |
| GET | `/api/billing-records/{id}` | Get by ID |
| GET | `/api/billing-records/bill-number/{num}` | Get by bill number |
| GET | `/api/billing-records/date-range?startDate=&endDate=` | Filter by date |
| POST | `/api/billing-records` | Create billing record |
| PUT | `/api/billing-records/{id}` | Update record |
| DELETE | `/api/billing-records/{id}` | Delete record |

### Dashboard (`/api/dashboard`)
Requires: `ROLE_SUPPLIER` or `ROLE_ADMIN`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/dashboard?timeFilter=monthly&year=2024` | Full dashboard data |
| GET | `/api/dashboard/summary` | Summary statistics |
| GET | `/api/dashboard/category-breakdown` | Sales by category |
| GET | `/api/dashboard/branch-performance` | Performance by branch |
| GET | `/api/dashboard/recent-activity` | Last 24h activity |

### Admin (`/api/admin`)
Requires: `ROLE_ADMIN`

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/admin/suppliers` | List all suppliers |
| POST | `/api/admin/suppliers` | Create supplier account |
| POST | `/api/admin/suppliers/{id}/deactivate` | Deactivate supplier |
| POST | `/api/admin/suppliers/{id}/reactivate` | Reactivate supplier |
| DELETE | `/api/admin/suppliers/{id}` | Delete supplier |
| GET | `/api/admin/stats` | Global system statistics |

---

## Swagger UI

Available in dev/staging at: `http://localhost:8080/swagger-ui.html`

## Health Check

```
GET /actuator/health
```

Returns application health including audit chain integrity and rate limiter status.

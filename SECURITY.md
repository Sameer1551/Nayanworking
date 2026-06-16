# Security Architecture

## Overview

Nayan Eye Care implements defense-in-depth security with multiple layers
protecting data confidentiality, integrity, and availability.

## Authentication

### JWT Access Tokens
- Algorithm: HMAC-SHA256
- Expiry: 24 hours (configurable)
- Claims: userId, email, userType, supplierKey
- Validated on every API request via `JwtAuthFilter`

### Refresh Token Rotation
- Opaque UUID tokens stored in MySQL
- Expiry: 7 days (configurable)
- On each use: old token revoked, new token issued
- On logout: all user tokens revoked
- Prevents token replay attacks

### Admin Dual-Password Authentication
- Admins require both primary and secondary passwords
- Mitigates single-credential compromise

## Authorization

### Role-Based Access Control (RBAC)
| Role | Access |
|------|--------|
| ADMIN | Global access to all data, user management |
| SUPPLIER | Own tenant data only |
| CUSTOMER | Limited profile and billing access |

### Row-Level Data Isolation (Multi-Tenancy)
- Every data entity has a `unique_key` column
- All queries filter by the authenticated supplier's key
- Enforced at the service layer via `SecurityUtils.getCurrentSupplierKey()`
- Admins bypass filtering for global visibility

## Encryption

### At Rest (AES-256-GCM)
- Sensitive fields encrypted before database storage
- Random 12-byte IV per encryption (no pattern leakage)
- Authenticated encryption (GCM provides integrity)
- Key rotation support: old key used as fallback for decryption

### In Transit
- HTTPS enforced in production
- JWT tokens transmitted via Authorization header only

## Rate Limiting

| Endpoint | Limit | Window |
|----------|-------|--------|
| `/api/auth/login` | 5 requests | 1 minute |
| `/api/**` (all other) | 100 requests | 1 minute |

- IP-based using Bucket4j token bucket algorithm
- Caffeine cache with 10-minute TTL prevents memory leaks
- Returns HTTP 429 with JSON error body
- All rate limit events logged to security audit

## Audit Logging

### Tamper-Evident Hash Chain
- Each audit entry includes SHA-256 hash of: `email|action|timestamp|previousHash`
- Creates a blockchain-like chain where altering any record breaks all subsequent hashes
- Chain integrity verified automatically on server startup
- Alerts logged at CRITICAL level if tampering detected

### Security Event Logging
- Structured JSON format (Logstash encoder)
- Separate `security.json` log file
- Events captured: 401, 403, 429, login attempts, token operations
- 30-day retention with daily rotation

## Input Validation
- Jakarta Bean Validation on all request DTOs
- `@Valid` annotation on controller request bodies
- Global exception handler returns consistent error format
- No raw entity exposure in API responses

## CORS Policy
- Explicitly configured allowed origins (no wildcards in production)
- Credentials allowed only for listed origins
- Specific allowed headers (not `*`)
- Pre-flight cache: 1 hour

## Security Headers
- `X-Correlation-ID` for request tracing
- Stateless session management (no JSESSIONID)
- CSRF disabled (stateless JWT architecture)


## Incident Response Procedures

### 1. Audit Chain Tampering Detected
- **Severity:** CRITICAL
- **Detection:** Server startup log or `/actuator/health` shows `auditChain: BROKEN`
- **Response:**
  1. Immediately isolate the database server
  2. Preserve current database state (snapshot/backup)
  3. Compare audit_logs table against last known-good backup
  4. Identify which records were modified (broken hash = tampered record)
  5. Investigate database access logs for unauthorized access
  6. Restore from backup if data integrity cannot be verified
  7. Rotate all credentials (DB, JWT secret, encryption keys)

### 2. Rate Limit Abuse / DDoS
- **Severity:** HIGH
- **Detection:** `rate_limit.triggered` metric spikes, security.json shows repeated 429s from same IP
- **Response:**
  1. Check if legitimate traffic spike or attack
  2. If attack: block offending IPs at firewall/WAF level
  3. Consider temporarily reducing rate limits
  4. Monitor for distributed attacks (many IPs, same pattern)
  5. Enable geo-blocking if attacks originate from specific regions

### 3. JWT Secret Compromise
- **Severity:** CRITICAL
- **Detection:** Unauthorized access with valid-looking tokens, or secret exposed in logs/repo
- **Response:**
  1. Immediately rotate `JWT_SECRET` environment variable
  2. Restart all application instances (invalidates all existing tokens)
  3. Revoke all refresh tokens: `DELETE FROM refresh_tokens`
  4. Force all users to re-authenticate
  5. Audit recent access logs for suspicious activity
  6. Investigate how the secret was exposed

### 4. Encryption Key Compromise
- **Severity:** HIGH
- **Detection:** Encryption key exposed in logs, repo, or unauthorized access to encrypted data
- **Response:**
  1. Generate new encryption key
  2. Set current key as `ENCRYPTION_OLD_KEY` for migration
  3. Set new key as `ENCRYPTION_KEY`
  4. Restart application — reads will use old key fallback, writes use new key
  5. Run data migration to re-encrypt all records with new key
  6. Remove old key after migration is complete

### 5. Unauthorized Admin Access
- **Severity:** CRITICAL
- **Detection:** Audit log shows admin actions from unknown IP or at unusual times
- **Response:**
  1. Immediately deactivate compromised admin account
  2. Rotate admin passwords (both primary and secondary)
  3. Review all admin actions in audit log since compromise
  4. Revert any unauthorized changes (supplier creation/deletion)
  5. Notify affected suppliers if their data was accessed

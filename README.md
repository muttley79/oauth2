# OAuth2 Authorization Server

A lightweight OAuth2 Authorization Server with mutual TLS (mTLS) client authentication, RSA-signed JWT tokens, and an admin REST API.

## Features

- **OAuth2 `client_credentials` grant** with mTLS client authentication
- **RS256-signed JWTs** with key rotation support
- **Admin API** secured by LDAP (Active Directory) authentication + HS256 JWT sessions
- **AD group-based access control** — admin login requires membership in configured groups
- **OpenID Connect Discovery** (`/.well-known/openid-configuration`) and **JWKS** (`/.well-known/jwks.json`)
- **Field-level encryption** — RSA private keys are AES-256-GCM encrypted at rest in the database
- **Key rotation** — multiple encryption keys with configurable active key; old data remains readable
- **Audit logging** — structured INFO-level logs for token issuance, admin login, and all admin CRUD operations
- **Health endpoint** (`/actuator/health`) for load balancer monitoring
- **Dev mode** — run with zero infrastructure (no database, no LDAP, no TLS)

## Prerequisites

- Java 21+
- Maven 3.9+
- Oracle Database (production) — not needed in dev mode
- Active Directory / LDAP server (production) — not needed in dev mode

## Quick Start (Dev Mode)

No database or LDAP required:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dexec.skip=true
```

The server starts on `http://localhost:8080` with:
- Any username/password works for admin login
- A signing key auto-generated and activated
- A sample OAuth client seeded
- All data in-memory (lost on restart)

## Production Setup

### Configuration

All configuration is in `application.yml`. Sensitive values should be wrapped with Jasypt `ENC(...)` and the master password provided via the `JASYPT_ENCRYPTOR_PASSWORD` environment variable.

| Environment Variable | Required | Description |
|----------------------|----------|-------------|
| `JASYPT_ENCRYPTOR_PASSWORD` | Yes | Master password for decrypting `ENC(...)` values in `application.yml` |

#### Key `application.yml` sections

```yaml
spring:
  datasource:
    url: jdbc:oracle:thin:@localhost:1521/XEPDB1
    username: oauth2
    password: ENC(...)          # Jasypt-encrypted
oauth2:
  issuer: https://your-domain.com
  admin:
    jwt-secret: ENC(...)        # Jasypt-encrypted, min 32 chars
    jwt-ttl-seconds: 3600
  ldap:
    url: ldap://your-ad-server:389
    base-dn: dc=corp,dc=com
    bind-dn:                    # bind DN (optional)
    bind-password:              # bind password (optional)
    user-search-base:           # relative to base-dn
    required-group-dns:         # AD groups required for admin login
      - CN=OAuth2Admins,OU=Groups,DC=corp,DC=com
  encryption:
    active-key-id: key1
    keys:
      - id: key1
        value: ENC(...)         # Base64-encoded AES-256 key, Jasypt-encrypted
      - id: key2
        value: ENC(...)         # rotation key
```

### LDAP / Active Directory

Admin login authenticates via **sAMAccountName** against Active Directory. If `required-group-dns` is configured, the user's `memberOf` attribute is checked — they must be a member of at least one listed group to log in.

### LDAPS Trust Store

For LDAPS with a custom CA, configure in `application.yml`:

```yaml
oauth2:
  ldap:
    trust-store: /path/to/truststore.p12
    trust-store-password: changeit
    trust-store-type: PKCS12
```

### Build

```bash
# Full build (backend + frontend from ../oauth2-ui)
mvn package

# Backend only
mvn package -Dexec.skip=true
```

### Run

```bash
export JASYPT_ENCRYPTOR_PASSWORD="your-master-password"
java -jar target/oauth2-server-1.0.0-SNAPSHOT.jar
```

## Architecture

### Authentication Flows

**OAuth2 clients** authenticate via mTLS. The server extracts the client certificate's SHA-256 fingerprint and matches it against registered clients.

**Admin users** authenticate via LDAP (sAMAccountName) with AD group membership verification, then receive an HS256-signed JWT for subsequent API calls.

### Security Filter Chains

| Order | Path Pattern | Authentication |
|-------|-------------|----------------|
| 0 | `/actuator/health` | None (public) |
| 0 | `/actuator/loggers/**` | Localhost only |
| 1 | `/oauth/**` | mTLS certificate |
| 2 | `/.well-known/**` | None (public) |
| 3 | `/api/admin/auth/**` | None (login endpoint) |
| 4 | `/api/admin/**` | Admin JWT |

### Data Layer

- **Oracle Database** — DDL scripts managed externally; JPA validates schema on startup (`ddl-auto: validate`)
- **In-memory caches** (ConcurrentHashMap) refreshed from DB every 30 seconds
- All reads served from cache; writes go to DB then update cache
- Cache refresh logs at INFO level; DB failures log a clean one-liner and continue serving from memory

### Field Encryption

RSA private keys stored in the `SIGNING_KEY` table are encrypted with AES-256-GCM:

- Each encrypted value has an `encryption_key_id` column tracking which AES key was used
- Multiple AES keys supported for rotation — change `active-key-id` to use a new key for new writes
- Existing data encrypted with old keys remains readable
- Rows with `encryption_key_id = NULL` are treated as plaintext (backward compatible)

## API Reference

### OAuth2 Endpoints

#### Issue Token
```
POST /oauth/token
Content-Type: application/x-www-form-urlencoded

grant_type=client_credentials&client_id=my-service&scope=openid
```
Requires mTLS client certificate. Returns:
```json
{
  "access_token": "eyJ...",
  "token_type": "Bearer",
  "expires_in": 3600,
  "scope": "openid"
}
```

#### OpenID Discovery
```
GET /.well-known/openid-configuration
```

#### JWKS
```
GET /.well-known/jwks.json
```

#### Health Check
```
GET /actuator/health
```
Returns `{"status":"UP"}`.

#### Runtime Log Level (localhost only)
```bash
# View current level
curl http://localhost:8080/actuator/loggers/com.cal.oauth2

# Change level
curl -X POST http://localhost:8080/actuator/loggers/com.cal.oauth2 \
  -H "Content-Type: application/json" -d '{"configuredLevel":"DEBUG"}'
```
Restricted to `127.0.0.1` / `::1` — remote requests get 403.

### Admin API

All admin endpoints (except login) require `Authorization: Bearer <admin-jwt>`.

#### Login
```
POST /api/admin/auth/login
Content-Type: application/json

{"username": "admin", "password": "secret"}
```

#### Clients
```
GET    /api/admin/clients           # List all
GET    /api/admin/clients/{id}      # Get by ID
POST   /api/admin/clients           # Create
PUT    /api/admin/clients/{id}      # Update
DELETE /api/admin/clients/{id}      # Delete
```

#### Signing Keys
```
GET    /api/admin/signing-keys              # List all
POST   /api/admin/signing-keys/generate     # Generate new RSA key
POST   /api/admin/signing-keys/import       # Import from PEM
POST   /api/admin/signing-keys/{kid}/activate  # Activate key
DELETE /api/admin/signing-keys/{kid}        # Delete key
```

#### Settings
```
GET /api/admin/settings           # List all
PUT /api/admin/settings/{key}     # Update
```

#### Cache Reload
```
POST /api/admin/reload            # Force cache refresh
```

## Project Structure

```
src/main/java/com/cal/oauth2/
├── cache/              # In-memory caches
├── config/             # SecurityConfig, LdapConfig, LdapSslSocketFactory, EncryptionProperties, JacksonConfig
├── controller/
│   ├── admin/          # Admin API controllers
│   └── oauth/          # OAuth2 controllers
├── dto/                # Request/response DTOs (Java records)
├── entity/             # JPA entities
├── exception/          # ErrorCode, OAuth2Exception, AdminExceptionHandler, OAuth2ExceptionHandler
├── repository/         # Spring Data JPA repositories
├── security/           # MtlsAuthenticationFilter, AdminJwtAuthenticationFilter, AdminJwtAuthenticationToken, CertificateUtils
├── service/            # Business logic
└── util/               # Key generation, PEM encoding
src/main/resources/
├── application.yml
├── application-dev.yml
└── logback.xml.sample    # Sample Logback config (rename to logback.xml to activate)
```

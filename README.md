# OAuth2 Authorization Server

A lightweight OAuth2 Authorization Server with mutual TLS (mTLS) client authentication, RSA-signed JWT tokens, and a React admin UI.

## Features

- **OAuth2 `client_credentials` grant** with mTLS client authentication
- **RS256-signed JWTs** with key rotation support
- **Admin API** secured by LDAP authentication + HS256 JWT sessions
- **React admin UI** for managing clients, signing keys, and settings
- **OpenID Connect Discovery** (`/.well-known/openid-configuration`) and **JWKS** (`/.well-known/jwks.json`)
- **Field-level encryption** — RSA private keys are AES-256-GCM encrypted at rest in the database
- **Key rotation** — multiple encryption keys with configurable active key; old data remains readable
- **Health endpoint** (`/actuator/health`) for load balancer monitoring
- **Dev mode** — run with zero infrastructure (no database, no LDAP, no TLS)
- **Runtime UI config** — change server list without rebuilding the frontend

## Prerequisites

- Java 21+
- Maven 3.9+
- Node.js 18+ and npm (for frontend build)
- Oracle Database (production) — not needed in dev mode
- LDAP server (production) — not needed in dev mode

## Quick Start (Dev Mode)

No database or LDAP required:

```bash
cd oauth2
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dexec.skip=true
```

The server starts on `http://localhost:8080` with:
- Any username/password works for admin login
- A signing key auto-generated and activated
- A sample OAuth client seeded
- All data in-memory (lost on restart)

For the frontend dev server:

```bash
cd oauth2-ui
npm install
npm run dev
```

Opens at `http://localhost:5173`.

## Production Setup

### Environment Variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `ADMIN_JWT_SECRET` | Yes | — | HS256 secret for admin JWTs (min 32 characters) |
| `DB_URL` | No | `jdbc:oracle:thin:@localhost:1521/XEPDB1` | Oracle JDBC URL |
| `DB_USERNAME` | No | `oauth2` | Database username |
| `DB_PASSWORD` | No | `oauth2` | Database password |
| `LDAP_URL` | No | `ldap://localhost:389` | LDAP server URL |
| `LDAP_BASE_DN` | No | `dc=example,dc=com` | LDAP base DN |
| `LDAP_BIND_DN` | No | — | LDAP bind DN (optional) |
| `LDAP_BIND_PASSWORD` | No | — | LDAP bind password (optional) |
| `LDAP_USER_SEARCH_BASE` | No | `ou=people` | LDAP user search base |
| `LDAP_USER_SEARCH_FILTER` | No | `(uid={0})` | LDAP user search filter |
| `SSL_ENABLED` | No | `false` | Enable TLS |
| `SSL_KEY_STORE` | No | — | Path to keystore |
| `SSL_KEY_STORE_PASSWORD` | No | — | Keystore password |
| `SSL_TRUST_STORE` | No | — | Path to truststore (for mTLS) |
| `SSL_TRUST_STORE_PASSWORD` | No | — | Truststore password |
| `ENCRYPTION_ACTIVE_KEY_ID` | No | `key1` | Active encryption key identifier |
| `ENCRYPTION_KEY_1` | No | — | Base64-encoded AES-256 key |
| `ENCRYPTION_KEY_2` | No | — | Base64-encoded AES-256 key (rotation) |
| `JASYPT_ENCRYPTOR_PASSWORD` | No | — | Master password for Jasypt `ENC()` decryption |
| `SERVER_PORT` | No | `8443` | Server port |
| `OAUTH2_ISSUER` | No | `https://localhost:8443` | JWT issuer claim |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173` | Allowed CORS origins |

### Build

```bash
# Full build (backend + frontend)
mvn package

# Backend only
mvn package -Dexec.skip=true
```

### Run

```bash
export ADMIN_JWT_SECRET="your-secret-at-least-32-characters-long"
java -jar target/oauth2-server-1.0.0-SNAPSHOT.jar
```

## Architecture

### Authentication Flows

**OAuth2 clients** authenticate via mTLS. The server extracts the client certificate's SHA-256 fingerprint and matches it against registered clients.

**Admin users** authenticate via LDAP and receive an HS256-signed JWT for subsequent API calls.

### Security Filter Chains

| Order | Path Pattern | Authentication |
|-------|-------------|----------------|
| 0 | `/actuator/health` | None (public) |
| 1 | `/oauth/**` | mTLS certificate |
| 2 | `/.well-known/**` | None (public) |
| 3 | `/api/admin/auth/**` | None (login endpoint) |
| 4 | `/api/admin/**` | Admin JWT |

### Data Layer

- **Oracle Database** with Flyway migrations
- **In-memory caches** (ConcurrentHashMap) refreshed from DB every 30 seconds
- All reads served from cache; writes go to DB then update cache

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

grant_type=client_credentials&scope=openid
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

## Frontend (oauth2-ui)

The React admin UI provides:

- Server selector (multi-server support)
- Dashboard overview
- Client management (list, create, edit, delete)
- Signing key management (generate, import, activate, delete)
- Server settings management

### Runtime Configuration

Server list is configured at runtime via `public/config.json`:

```json
{
  "servers": [
    { "id": "local", "name": "Local Dev", "url": "https://localhost:8443" },
    { "id": "prod", "name": "Production", "url": "https://auth.example.com" }
  ]
}
```

Change this file without rebuilding. Works with Docker volumes, Kubernetes ConfigMaps, etc.

### Frontend Commands

```bash
npm run dev         # Start Vite dev server (port 5173)
npm run build       # Type-check + production build
npm run typecheck   # TypeScript type-check only
npm run preview     # Preview production build
```

## Project Structure

```
oauth2/
├── src/main/java/com/cal/oauth2/
│   ├── cache/              # In-memory caches
│   ├── config/             # Spring configuration
│   ├── controller/
│   │   ├── admin/          # Admin API controllers
│   │   └── oauth/          # OAuth2 controllers
│   ├── dto/                # Request/response DTOs (Java records)
│   ├── entity/             # JPA entities
│   ├── exception/          # Error handling
│   ├── repository/         # Spring Data JPA repositories
│   ├── security/           # Auth filters
│   ├── service/            # Business logic
│   └── util/               # Key generation, PEM encoding
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   └── db/migration/       # Flyway SQL migrations
└── pom.xml

oauth2-ui/
├── public/config.json      # Runtime server config
├── src/
│   ├── api/                # API client functions
│   ├── components/         # React components
│   ├── config/             # Server config loader
│   ├── context/            # React contexts (Server, Auth)
│   ├── hooks/              # Custom hooks (TanStack Query)
│   ├── pages/              # Page components
│   ├── router/             # React Router config
│   └── types/              # TypeScript interfaces
├── package.json
└── vite.config.ts
```

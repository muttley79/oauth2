# OAuth2 Authorization Server

A lightweight OAuth2 Authorization Server with mutual TLS (mTLS) client authentication, RSA-signed JWT tokens, and a React admin UI.

## Repository Layout

```
oauth2/        — OAuth2 Authorization Server (Spring Boot backend)
oauth2-ui/     — Admin UI (Spring Boot reverse-proxy + React frontend)
```

---

## oauth2 — Authorization Server

### Features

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

### Prerequisites

- Java 21+
- Maven 3.9+
- Oracle Database (production) — not needed in dev mode
- Active Directory / LDAP server (production) — not needed in dev mode

### Quick Start (Dev Mode)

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

### Production Configuration

All configuration is in `application.yml`. Sensitive values should be wrapped with Jasypt `ENC(...)` and the master password provided via the `JASYPT_ENCRYPTOR_PASSWORD` environment variable.

| Environment Variable | Required | Description |
|----------------------|----------|-------------|
| `JASYPT_ENCRYPTOR_PASSWORD` | Yes | Master password for decrypting `ENC(...)` values in `application.yml` |

Key `application.yml` sections:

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
    user-search-base:           # relative to base-dn
    required-group-dns:         # AD groups required for admin login
      - CN=OAuth2Admins,OU=Groups,DC=corp,DC=com
  encryption:
    active-key-id: key1
    keys:
      - id: key1
        value: ENC(...)         # Base64-encoded AES-256 key, Jasypt-encrypted
```

For LDAPS with a custom CA:

```yaml
oauth2:
  ldap:
    trust-store: /path/to/truststore.p12
    trust-store-password: changeit
    trust-store-type: PKCS12
```

### Build & Run

```bash
cd oauth2

# Compile only (skip npm)
mvn compile -Dexec.skip=true

# Full build
mvn package -Dexec.skip=true

# Run
export JASYPT_ENCRYPTOR_PASSWORD="your-master-password"
java -jar target/oauth2-server.jar
```

### Security Filter Chains

| Order | Path Pattern | Authentication |
|-------|-------------|----------------|
| 0 | `/actuator/health` | None (public) |
| 0 | `/actuator/loggers/**` | Localhost only |
| 1 | `/oauth/**` | mTLS certificate |
| 2 | `/.well-known/**` | None (public) |
| 3 | `/api/admin/auth/**` | None (login endpoint) |
| 4 | `/api/admin/**` | Admin JWT |

### OAuth2 Endpoints

```
POST /oauth/token                           # Issue access token (requires mTLS)
GET  /.well-known/openid-configuration      # OpenID Connect discovery
GET  /.well-known/jwks.json                 # JSON Web Key Set
GET  /actuator/health                       # Health check
```

### Admin API

All endpoints except login require `Authorization: Bearer <admin-jwt>`.

```
POST   /api/admin/auth/login                # LDAP login
GET    /api/admin/clients                   # List clients
POST   /api/admin/clients                   # Create client
PUT    /api/admin/clients/{id}              # Update client
DELETE /api/admin/clients/{id}              # Delete client
GET    /api/admin/signing-keys              # List signing keys
POST   /api/admin/signing-keys/generate     # Generate RSA key
POST   /api/admin/signing-keys/import       # Import PEM key
POST   /api/admin/signing-keys/{kid}/activate
DELETE /api/admin/signing-keys/{kid}
GET    /api/admin/settings                  # List settings
PUT    /api/admin/settings/{key}            # Update setting
POST   /api/admin/reload                    # Force cache refresh
```

### Project Structure

```
oauth2/src/main/java/com/arnonse/oauth2/
├── cache/          — In-memory caches (refreshed from DB every 30s)
├── config/         — SecurityConfig, LdapConfig, EncryptionProperties, JacksonConfig
├── controller/
│   ├── admin/      — Admin API controllers
│   └── oauth/      — OAuth2 endpoints
├── dto/            — Request/response records
├── entity/         — JPA entities (OAuthClient, SigningKey, ServerSetting)
├── exception/      — ErrorCode, OAuth2Exception, exception handlers
├── repository/     — Spring Data JPA repositories
├── security/       — mTLS and JWT authentication filters
├── service/        — Business logic
└── util/           — Key generation, PEM encoding
```

---

## oauth2-ui — Admin UI

### Features

- **Reverse proxy** — backend URL is never exposed to the browser
- **Client management** — create, edit, delete OAuth clients with mTLS certificate upload
- **Signing key management** — generate, import, activate, delete RSA signing keys
- **Scope management** — define and manage OAuth2 scopes
- **Server settings** — view and update server configuration

### Prerequisites

- Java 21+
- Maven 3.9+
- Node.js 18+ and npm

### Quick Start

```bash
cd oauth2-ui

# Full build (npm install + React build + JAR)
mvn package

# Run on port 3000
java -jar target/oauth2-ui.jar
```

Opens at `http://localhost:3000`. Proxies to backend at `https://localhost:8443` by default.

### Dev Mode

```bash
cd oauth2-ui
mvn spring-boot:run -Dexec.skip=true -Dspring-boot.run.profiles=dev
```

Proxies to `http://localhost:8080` (backend in dev mode).

### Frontend Hot Reload

```bash
# Terminal 1: Spring Boot (port 3000)
cd oauth2-ui && mvn spring-boot:run -Dexec.skip=true -Dspring-boot.run.profiles=dev

# Terminal 2: Vite dev server (port 5173, proxies /api/ui and /proxy to port 3000)
cd oauth2-ui && npm run dev
```

### Configuration

Edit `oauth2-ui/src/main/resources/application.yml`:

```yaml
backend:
  url: https://localhost:8443
  environment: production
```

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `3000` | HTTP port |
| `backend.url` | `https://localhost:8443` | Backend server URL |
| `backend.environment` | — | Label shown in dashboard (`dev`, `test`, `prod`, …) |
| `backend.trust-store` | — | Truststore path for HTTPS backends |
| `backend.trust-store-password` | — | Truststore password |
| `backend.trust-store-type` | `PKCS12` | Truststore format |
| `backend.connect-timeout-ms` | `5000` | Backend connect timeout |
| `backend.read-timeout-ms` | `30000` | Backend read timeout |

### Build Commands

```bash
cd oauth2-ui
mvn compile -Dexec.skip=true   # Java compile only
mvn package                     # Full build (npm + Java + JAR)
npm run dev                     # Vite dev server (port 5173)
npm run build                   # Frontend production build
npm run typecheck               # TypeScript type-check
```

### Project Structure

```
oauth2-ui/src/main/java/com/arnonse/oauth2ui/   # Spring Boot backend
├── OAuth2UiApplication.java
├── config/
│   ├── BackendConfig.java       # backend.* config properties
│   ├── RestClientConfig.java    # SSL-aware RestClient bean
│   └── WebConfig.java           # SPA fallback (index.html)
└── controller/
    ├── ConfigController.java    # GET /api/ui/config
    └── ProxyController.java     # /proxy/** reverse proxy

oauth2-ui/src/                   # React/TypeScript frontend
├── api/                         # Axios API client functions
├── components/                  # React components
├── context/                     # Auth context
├── hooks/                       # TanStack Query hooks
├── pages/                       # Page components
├── router/                      # Route definitions
├── types/                       # TypeScript interfaces
└── utils/                       # Certificate fingerprint/parser
```

---

## Running Both Together (Dev)

```bash
# Terminal 1 — backend
cd oauth2
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dexec.skip=true

# Terminal 2 — UI Spring Boot proxy
cd oauth2-ui
mvn spring-boot:run -Dexec.skip=true -Dspring-boot.run.profiles=dev

# Terminal 3 — Vite hot reload (optional)
cd oauth2-ui
npm run dev
```

Then open `http://localhost:5173` (Vite) or `http://localhost:3000` (Spring Boot UI).

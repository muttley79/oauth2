# CLAUDE.md — OAuth2 Authorization Server (Backend)

## Project Overview

Spring Boot OAuth2 Authorization Server with mTLS client authentication, LDAP-based admin login, and an admin REST API. Paired with a separate React admin UI in `../oauth2-ui`.

## Tech Stack

- Java 21, Spring Boot 3.4.2, Spring Security, Spring Data JPA, Flyway, Bouncy Castle, JJWT 0.12.6, Jasypt
- Database: Oracle

## Package Structure

Root package: `com.cal.oauth2`

```
cache/          — In-memory caches (ClientCache, SigningKeyCache, SettingCache, DataCacheManager)
config/         — Spring config (SecurityConfig, LdapConfig, CorsConfig, EncryptionProperties, JacksonConfig)
controller/
  admin/        — Admin API: AuthController, ClientController, SigningKeyController, SettingController, ReloadController
  oauth/        — OAuth2 endpoints: TokenController, JwksController, DiscoveryController
dto/request/    — Java records for request bodies
dto/response/   — Java records for response bodies
entity/         — JPA entities: OAuthClient, SigningKey, ServerSetting
exception/      — ErrorCode enum, OAuth2Exception, exception handlers
repository/     — Spring Data JPA repositories
security/       — MtlsAuthenticationFilter, AdminJwtAuthenticationFilter, CertificateUtils
service/        — Business logic: TokenService, ClientService, SigningKeyService, SettingService, LdapAuthService, FieldEncryptionService, AdminTokenService, JwksService
util/           — KeyPairGenerator, PemUtils
```

## Key Architecture Decisions

- **Caching:** All data is served from ConcurrentHashMap caches, refreshed from DB every 30s. Services write to DB then update cache.
- **Repositories are Optional:** Services inject `Optional<XxxRepository>` to support dev mode (no DB).
- **Field encryption:** Private keys are AES-256-GCM encrypted in DB via `FieldEncryptionService`. The `encryptionKeyId` column tracks which key was used. Cache holds decrypted values only.
- **Security filter chains** are ordered 0-4: actuator health → OAuth mTLS → well-known (public) → admin auth (public) → admin API (JWT).
- **Dev mode** (`--spring.profiles.active=dev`): No DB, no LDAP, no TLS. All data in-memory. Any credentials work for admin login.

## Build & Run

```bash
# Compile (skip UI build)
mvn compile -Dexec.skip=true

# Full build (includes UI from ../oauth2-ui)
mvn package

# Run production (requires Oracle DB, LDAP, env vars)
java -jar target/oauth2-server-1.0.0-SNAPSHOT.jar

# Run dev mode (no infrastructure needed)
mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dexec.skip=true

# Tests
mvn test -Dexec.skip=true
```

## Environment Variables

| Variable | Description |
|----------|-------------|
| `JASYPT_ENCRYPTOR_PASSWORD` | **Required.** Master password for Jasypt `ENC(...)` value decryption |

All other configuration is in `application.yml` (or overridden via Spring Boot externalized config). Sensitive values in `application.yml` should use Jasypt `ENC(...)` wrappers.

## Database Migrations

Flyway migrations in `src/main/resources/db/migration/`:
- `V1__initial_schema.sql` — Creates OAUTH_CLIENT, SIGNING_KEY, SERVER_SETTING tables
- `V2__add_encryption_key_id.sql` — Adds `encryption_key_id` column to SIGNING_KEY

## API Endpoints

| Method | Path | Auth | Description |
|--------|------|------|-------------|
| POST | `/oauth/token` | mTLS | Issue OAuth2 access token |
| GET | `/.well-known/openid-configuration` | None | OpenID Connect discovery |
| GET | `/.well-known/jwks.json` | None | JSON Web Key Set |
| GET | `/actuator/health` | None | Health check (for load balancers) |
| POST | `/api/admin/auth/login` | None | Admin LDAP login |
| GET/POST/PUT/DELETE | `/api/admin/clients/**` | Admin JWT | Client CRUD |
| GET/POST/DELETE | `/api/admin/signing-keys/**` | Admin JWT | Signing key management |
| GET/PUT | `/api/admin/settings/**` | Admin JWT | Server settings |
| POST | `/api/admin/reload` | Admin JWT | Force cache reload |

## Common Patterns

- DTOs are Java records (immutable)
- Entity → Response DTO mapping happens in controllers
- All writes go through services → repo.save() → cache.put()
- `@Transactional` on service write methods
- Errors use `OAuth2Exception` with `ErrorCode` enum

# CLAUDE.md — OAuth2 Admin UI

## Project Overview

Spring Boot application that serves the React admin UI and reverse-proxies API requests to the OAuth2 backend server. Backend URL is never exposed to the browser.

## Tech Stack

**Backend (Java):** Spring Boot 3.4.2, Java 21, Apache HttpClient 5 (SSL-aware RestClient)
**Frontend (React):** React 19, TypeScript 5.7, Vite 6, React Bootstrap, TanStack Query 5, Axios, React Router 7, @peculiar/x509

## Architecture

```
Browser ──> oauth2-ui JAR (port 3000) ──proxy──> oauth2 backend
            ├── GET /api/ui/config       → UI config (environment name)
            ├── /proxy/**                → reverse proxy to backend
            └── /** (static)             → React SPA from classpath:/static/
```

## Commands

```bash
# Java compile only (skip npm)
mvn compile -Dexec.skip=true

# Full build (npm install + build + Java + package JAR)
mvn package

# Run Spring Boot (port 3000)
mvn spring-boot:run -Dexec.skip=true

# Run with dev profile (proxies to http://localhost:8080)
mvn spring-boot:run -Dexec.skip=true -Dspring-boot.run.profiles=dev

# Frontend dev server (port 5173, proxies /api/ui and /proxy to localhost:3000)
npm run dev

# TypeScript type-check
npm run typecheck
```

## Package Structure

```
src/main/java/com/arnonse/oauth2ui/
├── OAuth2UiApplication.java           # Main class
├── config/
│   ├── BackendConfig.java             # @ConfigurationProperties for backend.url + environment + trust/timeout
│   ├── RestClientConfig.java          # RestClient bean (SSL trust, timeouts)
│   └── WebConfig.java                 # SPA fallback (index.html for unknown paths)
└── controller/
    ├── ConfigController.java          # GET /api/ui/config (environment name)
    └── ProxyController.java           # /proxy/** reverse proxy
```

```
src/                                   # React/TypeScript source
├── api/                               # API client functions
├── components/                        # React components
│   ├── clients/                       # CertificateDetails, ClientForm, ClientList
│   └── ...                            # auth/, common/, layout/, settings/, signing-keys/
├── context/                           # Auth context
├── hooks/                             # TanStack Query hooks
├── pages/                             # Page components
├── router/                            # Route definitions
├── styles.css                         # Global styles
├── types/                             # TypeScript interfaces
└── utils/                             # certFingerprint.ts, certParser.ts
```

## Configuration

`application.yml` — main config:
- `server.port` (default 3000, env `SERVER_PORT`)
- `backend.url` — backend server URL (default `https://localhost:8443`)
- `backend.environment` — environment label shown in dashboard (e.g. `dev`, `test`, `beta`, `prod`; env `BACKEND_ENVIRONMENT`)
- `backend.trust-store` / `backend.trust-store-password` / `backend.trust-store-type` (JKS/PKCS12 truststore for HTTPS backends)
- `backend.connect-timeout-ms` / `backend.read-timeout-ms`

`application-dev.yml` — dev profile overrides (`backend.url: http://localhost:8080`, `backend.environment: dev`).

## Key Patterns

- **Proxy architecture:** Browser never sees backend URL. All API calls go through `/proxy/...`
- **SPA fallback:** Unknown paths serve `index.html` so React Router works. Controllers (`/api/**`, `/proxy/**`) take priority.
- **SSL trust:** `backend.trust-store` configures a custom truststore (JKS/PKCS12) for HTTPS proxy connections to the backend server.

## Logging

- `ProxyController` emits structured key-value audit logs for every proxied request (`event=proxy_request`) and error (`event=proxy_error`).
- `logback.xml.sample` in `src/main/resources/` shows how to split audit logs (`com.arnonse.oauth2ui.controller`) into a separate file. Not active by default — Spring Boot defaults apply (stdout only).

## Dev Workflow

1. Start backend: `mvn spring-boot:run -Dspring-boot.run.profiles=dev -Dexec.skip=true -f ../oauth2/pom.xml`
2. Start UI Spring Boot: `mvn spring-boot:run -Dexec.skip=true -Dspring-boot.run.profiles=dev`
3. Start Vite dev server: `npm run dev` (hot reload on port 5173, proxies to Spring Boot on 3000)

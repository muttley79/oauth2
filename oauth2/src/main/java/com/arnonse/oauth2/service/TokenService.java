package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.ClientCache;
import com.arnonse.oauth2.cache.ScopeCache;
import com.arnonse.oauth2.cache.SettingCache;
import com.arnonse.oauth2.cache.SigningKeyCache;
import com.arnonse.oauth2.config.IssuerConfig;
import com.arnonse.oauth2.dto.response.TokenIssuanceResult;
import com.arnonse.oauth2.dto.response.TokenResponse;
import com.arnonse.oauth2.entity.OAuthClient;
import com.arnonse.oauth2.entity.ScopeDefinition;
import com.arnonse.oauth2.entity.SigningKey;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.util.PemUtils;
import io.jsonwebtoken.Jwts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.PrivateKey;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class TokenService {

    private final ClientCache clientCache;
    private final SigningKeyCache signingKeyCache;
    private final SettingCache settingCache;
    private final ScopeCache scopeCache;
    private final IssuerConfig issuerConfig;

    public TokenService(ClientCache clientCache,
                        SigningKeyCache signingKeyCache,
                        SettingCache settingCache,
                        ScopeCache scopeCache,
                        IssuerConfig issuerConfig) {
        this.clientCache = clientCache;
        this.signingKeyCache = signingKeyCache;
        this.settingCache = settingCache;
        this.scopeCache = scopeCache;
        this.issuerConfig = issuerConfig;
    }

    public TokenIssuanceResult issueToken(String clientId, String certFingerprint, String grantType, String requestedScope) {
        if (!"client_credentials".equals(grantType)) {
            throw new OAuth2Exception(ErrorCode.UNSUPPORTED_GRANT_TYPE,
                    "Unsupported grant type: " + grantType);
        }

        OAuthClient client = clientCache.getByClientId(clientId)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                        "Unknown client_id", HttpStatus.UNAUTHORIZED));

        if (!certFingerprint.equalsIgnoreCase(client.getCertFingerprintSha256())) {
            throw new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                    "client_id does not match the certificate", HttpStatus.UNAUTHORIZED);
        }

        if (!client.isEnabled()) {
            throw new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                    "Client is disabled", HttpStatus.UNAUTHORIZED);
        }

        String scope = resolveScope(client, requestedScope);

        List<String> audiences = resolveAudiences(scope);

        SigningKey activeKey = signingKeyCache.getActiveKey()
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NO_ACTIVE_KEY,
                        "No active signing key configured", HttpStatus.INTERNAL_SERVER_ERROR));

        long ttl = resolveTtl(client);
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(ttl);
        String jti = UUID.randomUUID().toString();

        String issuer = issuerConfig.getIssuer();
        PrivateKey privateKey = PemUtils.decodePrivateKey(activeKey.getPrivateKeyPem());

        String jwt = Jwts.builder()
                .header().keyId(activeKey.getKid()).and()
                .issuer(issuer)
                .subject(client.getClientId())
                .audience().add(audiences).and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .id(jti)
                .claim("scope", scope)
                .claim("client_id", client.getClientId())
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();

        TokenResponse tokenResponse = new TokenResponse(jwt, "Bearer", ttl, scope);
        return new TokenIssuanceResult(tokenResponse, client.getClientId(), scope, jti, activeKey.getKid(), ttl);
    }

    private String resolveScope(OAuthClient client, String requestedScope) {
        if (requestedScope == null || requestedScope.isBlank()) {
            return client.getScopes() != null ? client.getScopes() : "";
        }

        if (client.getScopes() == null || client.getScopes().isBlank()) {
            return requestedScope;
        }

        Set<String> allowedScopes = Set.of(client.getScopes().split("\\s+"));
        String[] requested = requestedScope.split("\\s+");
        for (String s : requested) {
            if (!allowedScopes.contains(s)) {
                throw new OAuth2Exception(ErrorCode.INVALID_SCOPE,
                        "Scope not allowed: " + s);
            }
        }
        return requestedScope;
    }

    private List<String> resolveAudiences(String scope) {
        if (scope == null || scope.isBlank()) {
            return List.of(issuerConfig.getIssuer());
        }

        String[] scopeTokens = scope.split("\\s+");
        List<String> audiences = new ArrayList<>();
        for (String s : scopeTokens) {
            ScopeDefinition def = scopeCache.getByName(s)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.INVALID_SCOPE,
                            "Undefined scope: " + s));
            if (!audiences.contains(def.getAudience())) {
                audiences.add(def.getAudience());
            }
        }
        return audiences;
    }

    private long resolveTtl(OAuthClient client) {
        if (client.getTokenTtlSeconds() != null) {
            return client.getTokenTtlSeconds();
        }
        return settingCache.getValue("default_token_ttl_seconds")
                .map(Long::parseLong)
                .orElse(3600L);
    }
}

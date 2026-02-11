package com.cal.oauth2.service;

import com.cal.oauth2.cache.ClientCache;
import com.cal.oauth2.cache.SettingCache;
import com.cal.oauth2.cache.SigningKeyCache;
import com.cal.oauth2.dto.response.TokenIssuanceResult;
import com.cal.oauth2.dto.response.TokenResponse;
import com.cal.oauth2.entity.OAuthClient;
import com.cal.oauth2.entity.SigningKey;
import com.cal.oauth2.exception.ErrorCode;
import com.cal.oauth2.exception.OAuth2Exception;
import com.cal.oauth2.util.PemUtils;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.PrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.UUID;

@Service
public class TokenService {

    private final ClientCache clientCache;
    private final SigningKeyCache signingKeyCache;
    private final SettingCache settingCache;
    private final String issuer;

    public TokenService(ClientCache clientCache,
                        SigningKeyCache signingKeyCache,
                        SettingCache settingCache,
                        @Value("${oauth2.issuer}") String issuer) {
        this.clientCache = clientCache;
        this.signingKeyCache = signingKeyCache;
        this.settingCache = settingCache;
        this.issuer = issuer;
    }

    public TokenIssuanceResult issueToken(String clientId, String certFingerprint, String grantType, String requestedScope) {
        if (!"client_credentials".equals(grantType)) {
            throw new OAuth2Exception(ErrorCode.UNSUPPORTED_GRANT_TYPE,
                    "Unsupported grant type: " + grantType);
        }

        OAuthClient client = clientCache.getByFingerprint(certFingerprint)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                        "No client registered for this certificate", HttpStatus.UNAUTHORIZED));

        if (!client.getClientId().equals(clientId)) {
            throw new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                    "client_id does not match the certificate", HttpStatus.UNAUTHORIZED);
        }

        if (!client.isEnabled()) {
            throw new OAuth2Exception(ErrorCode.INVALID_CLIENT,
                    "Client is disabled", HttpStatus.UNAUTHORIZED);
        }

        String scope = resolveScope(client, requestedScope);

        SigningKey activeKey = signingKeyCache.getActiveKey()
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NO_ACTIVE_KEY,
                        "No active signing key configured", HttpStatus.INTERNAL_SERVER_ERROR));

        long ttl = resolveTtl(client);
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(ttl);
        String jti = UUID.randomUUID().toString();

        PrivateKey privateKey = PemUtils.decodePrivateKey(activeKey.getPrivateKeyPem());

        String jwt = Jwts.builder()
                .header().keyId(activeKey.getKid()).and()
                .issuer(issuer)
                .subject(client.getClientId())
                .audience().add(issuer).and()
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

    private long resolveTtl(OAuthClient client) {
        if (client.getTokenTtlSeconds() != null) {
            return client.getTokenTtlSeconds();
        }
        return settingCache.getValue("default_token_ttl_seconds")
                .map(Long::parseLong)
                .orElse(3600L);
    }
}

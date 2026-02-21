package com.arnonse.oauth2.dto.response;

public record TokenIssuanceResult(
        TokenResponse tokenResponse,
        String clientId,
        String grantedScope,
        String jti,
        String kid,
        long ttlSeconds
) {}

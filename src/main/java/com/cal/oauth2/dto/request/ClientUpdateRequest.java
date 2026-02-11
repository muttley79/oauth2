package com.cal.oauth2.dto.request;

public record ClientUpdateRequest(
        String clientName,
        String certFingerprintSha256,
        String certPem,
        String scopes,
        Boolean enabled,
        Integer tokenTtlSeconds
) {}

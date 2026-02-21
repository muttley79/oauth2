package com.arnonse.oauth2.dto.response;

import com.arnonse.oauth2.entity.OAuthClient;
import java.time.Instant;

public record ClientResponse(
        String id,
        String clientId,
        String clientName,
        String certFingerprintSha256,
        String certPem,
        String scopes,
        boolean enabled,
        Integer tokenTtlSeconds,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static ClientResponse from(OAuthClient client) {
        return new ClientResponse(
                client.getId(),
                client.getClientId(),
                client.getClientName(),
                client.getCertFingerprintSha256(),
                client.getCertPem(),
                client.getScopes(),
                client.isEnabled(),
                client.getTokenTtlSeconds(),
                client.getCreatedBy(),
                client.getCreatedAt(),
                client.getUpdatedAt()
        );
    }
}

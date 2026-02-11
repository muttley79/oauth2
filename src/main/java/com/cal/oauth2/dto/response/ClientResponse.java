package com.cal.oauth2.dto.response;

import com.cal.oauth2.entity.OAuthClient;
import java.time.Instant;

public record ClientResponse(
        String id,
        String clientId,
        String clientName,
        String certFingerprintSha256,
        String scopes,
        boolean enabled,
        Integer tokenTtlSeconds,
        Instant createdAt,
        Instant updatedAt
) {
    public static ClientResponse from(OAuthClient client) {
        return new ClientResponse(
                client.getId(),
                client.getClientId(),
                client.getClientName(),
                client.getCertFingerprintSha256(),
                client.getScopes(),
                client.isEnabled(),
                client.getTokenTtlSeconds(),
                client.getCreatedAt(),
                client.getUpdatedAt()
        );
    }
}

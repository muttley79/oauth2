package com.cal.oauth2.dto.response;

import com.cal.oauth2.entity.SigningKey;
import java.time.Instant;

public record SigningKeyResponse(
        String id,
        String kid,
        String algorithm,
        String publicKeyPem,
        boolean active,
        String createdBy,
        Instant createdAt,
        Instant expiresAt
) {
    public static SigningKeyResponse from(SigningKey key) {
        return new SigningKeyResponse(
                key.getId(),
                key.getKid(),
                key.getAlgorithm(),
                key.getPublicKeyPem(),
                key.isActive(),
                key.getCreatedBy(),
                key.getCreatedAt(),
                key.getExpiresAt()
        );
    }
}

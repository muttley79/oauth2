package com.arnonse.oauth2.dto.response;

import com.arnonse.oauth2.entity.ScopeDefinition;
import java.time.Instant;

public record ScopeResponse(
        String name,
        String audience,
        String description,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static ScopeResponse from(ScopeDefinition scope) {
        return new ScopeResponse(
                scope.getName(),
                scope.getAudience(),
                scope.getDescription(),
                scope.getCreatedBy(),
                scope.getCreatedAt(),
                scope.getUpdatedAt()
        );
    }
}

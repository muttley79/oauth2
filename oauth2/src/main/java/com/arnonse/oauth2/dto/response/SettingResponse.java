package com.arnonse.oauth2.dto.response;

import com.arnonse.oauth2.entity.ServerSetting;
import java.time.Instant;

public record SettingResponse(
        String key,
        String value,
        String description,
        Instant updatedAt
) {
    public static SettingResponse from(ServerSetting setting) {
        return new SettingResponse(
                setting.getKey(),
                setting.getValue(),
                setting.getDescription(),
                setting.getUpdatedAt()
        );
    }
}

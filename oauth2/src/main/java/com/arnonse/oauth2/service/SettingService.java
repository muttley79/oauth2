package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.SettingCache;
import com.arnonse.oauth2.dto.request.SettingUpdateRequest;
import com.arnonse.oauth2.entity.ServerSetting;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.repository.ServerSettingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class SettingService {

    private final Optional<ServerSettingRepository> settingRepo;
    private final SettingCache settingCache;

    public SettingService(Optional<ServerSettingRepository> settingRepo, SettingCache settingCache) {
        this.settingRepo = settingRepo;
        this.settingCache = settingCache;
    }

    public List<ServerSetting> getAllSettings() {
        return settingCache.getAll();
    }

    public ServerSetting getSetting(String key) {
        return settingCache.get(key)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                        "Setting not found: " + key, HttpStatus.NOT_FOUND));
    }

    public ServerSetting updateSetting(String key, SettingUpdateRequest request) {
        if (settingRepo.isPresent()) {
            ServerSetting setting = settingRepo.get().findById(key)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Setting not found: " + key, HttpStatus.NOT_FOUND));

            setting.setValue(request.value());
            if (request.description() != null) {
                setting.setDescription(request.description());
            }

            ServerSetting saved = settingRepo.get().save(setting);
            settingCache.put(saved);
            return saved;
        } else {
            // Dev mode: cache only
            ServerSetting setting = settingCache.get(key)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Setting not found: " + key, HttpStatus.NOT_FOUND));

            setting.setValue(request.value());
            if (request.description() != null) {
                setting.setDescription(request.description());
            }
            setting.setUpdatedAt(Instant.now());
            settingCache.put(setting);
            return setting;
        }
    }
}

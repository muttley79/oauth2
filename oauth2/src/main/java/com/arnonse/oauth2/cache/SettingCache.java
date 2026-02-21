package com.arnonse.oauth2.cache;

import com.arnonse.oauth2.entity.ServerSetting;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SettingCache {

    private final ConcurrentHashMap<String, ServerSetting> settings = new ConcurrentHashMap<>();

    public void loadAll(List<ServerSetting> settingList) {
        settings.clear();
        for (ServerSetting setting : settingList) {
            settings.put(setting.getKey(), setting);
        }
    }

    public void put(ServerSetting setting) {
        settings.put(setting.getKey(), setting);
    }

    public Optional<String> getValue(String key) {
        ServerSetting setting = settings.get(key);
        return setting != null ? Optional.of(setting.getValue()) : Optional.empty();
    }

    public Optional<ServerSetting> get(String key) {
        return Optional.ofNullable(settings.get(key));
    }

    public List<ServerSetting> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(settings.values()));
    }

    public int size() {
        return settings.size();
    }
}

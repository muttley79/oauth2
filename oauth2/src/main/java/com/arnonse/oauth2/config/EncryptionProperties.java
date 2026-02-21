package com.arnonse.oauth2.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@ConfigurationProperties(prefix = "oauth2.encryption")
public class EncryptionProperties {

    private String activeKeyId;
    private List<KeyEntry> keys = new ArrayList<>();

    public String getActiveKeyId() {
        return activeKeyId;
    }

    public void setActiveKeyId(String activeKeyId) {
        this.activeKeyId = activeKeyId;
    }

    public List<KeyEntry> getKeys() {
        return keys;
    }

    public void setKeys(List<KeyEntry> keys) {
        this.keys = keys;
    }

    public Map<String, String> getKeysAsMap() {
        return keys.stream()
                .filter(k -> k.getId() != null && k.getValue() != null)
                .collect(Collectors.toMap(KeyEntry::getId, KeyEntry::getValue));
    }

    public static class KeyEntry {
        private String id;
        private String value;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getValue() { return value; }
        public void setValue(String value) { this.value = value; }
    }
}

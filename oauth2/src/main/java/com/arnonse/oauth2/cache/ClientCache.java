package com.arnonse.oauth2.cache;

import com.arnonse.oauth2.entity.OAuthClient;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ClientCache {

    private final ConcurrentHashMap<String, OAuthClient> byId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, OAuthClient> byClientId = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, OAuthClient> byFingerprint = new ConcurrentHashMap<>();

    public void loadAll(List<OAuthClient> clients) {
        byId.clear();
        byClientId.clear();
        byFingerprint.clear();
        for (OAuthClient client : clients) {
            put(client);
        }
    }

    public void put(OAuthClient client) {
        byId.put(client.getId(), client);
        byClientId.put(client.getClientId(), client);
        if (client.getCertFingerprintSha256() != null) {
            byFingerprint.put(client.getCertFingerprintSha256().toLowerCase(), client);
        }
    }

    public void remove(String id) {
        OAuthClient removed = byId.remove(id);
        if (removed != null) {
            byClientId.remove(removed.getClientId());
            if (removed.getCertFingerprintSha256() != null) {
                byFingerprint.remove(removed.getCertFingerprintSha256().toLowerCase());
            }
        }
    }

    public Optional<OAuthClient> getById(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Optional<OAuthClient> getByClientId(String clientId) {
        return Optional.ofNullable(byClientId.get(clientId));
    }

    public Optional<OAuthClient> getByFingerprint(String fingerprint) {
        return Optional.ofNullable(byFingerprint.get(fingerprint.toLowerCase()));
    }

    public List<OAuthClient> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(byId.values()));
    }

    public int size() {
        return byId.size();
    }
}

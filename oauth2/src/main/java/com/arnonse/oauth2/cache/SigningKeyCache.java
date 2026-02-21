package com.arnonse.oauth2.cache;

import com.arnonse.oauth2.entity.SigningKey;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class SigningKeyCache {

    private final ConcurrentHashMap<String, SigningKey> byKid = new ConcurrentHashMap<>();
    private final AtomicReference<SigningKey> activeKey = new AtomicReference<>();

    public void loadAll(List<SigningKey> keys) {
        byKid.clear();
        activeKey.set(null);
        for (SigningKey key : keys) {
            byKid.put(key.getKid(), key);
            if (key.isActive()) {
                activeKey.set(key);
            }
        }
    }

    public void put(SigningKey key) {
        byKid.put(key.getKid(), key);
        if (key.isActive()) {
            activeKey.set(key);
        }
    }

    public void remove(String kid) {
        SigningKey removed = byKid.remove(kid);
        if (removed != null && removed.isActive()) {
            activeKey.set(null);
        }
    }

    public void setActive(String kid) {
        // Deactivate current
        SigningKey current = activeKey.get();
        if (current != null) {
            current.setActive(false);
        }
        // Activate new
        SigningKey newActive = byKid.get(kid);
        if (newActive != null) {
            newActive.setActive(true);
            activeKey.set(newActive);
        }
    }

    public Optional<SigningKey> getByKid(String kid) {
        return Optional.ofNullable(byKid.get(kid));
    }

    public Optional<SigningKey> getActiveKey() {
        return Optional.ofNullable(activeKey.get());
    }

    public List<SigningKey> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(byKid.values()));
    }

    public int size() {
        return byKid.size();
    }
}

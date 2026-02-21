package com.arnonse.oauth2.cache;

import com.arnonse.oauth2.entity.ScopeDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ScopeCache {

    private final ConcurrentHashMap<String, ScopeDefinition> scopes = new ConcurrentHashMap<>();

    public void loadAll(List<ScopeDefinition> scopeList) {
        scopes.clear();
        for (ScopeDefinition scope : scopeList) {
            scopes.put(scope.getName(), scope);
        }
    }

    public void put(ScopeDefinition scope) {
        scopes.put(scope.getName(), scope);
    }

    public void remove(String name) {
        scopes.remove(name);
    }

    public Optional<ScopeDefinition> getByName(String name) {
        return Optional.ofNullable(scopes.get(name));
    }

    public Optional<String> getAudienceForScope(String name) {
        ScopeDefinition scope = scopes.get(name);
        return scope != null ? Optional.of(scope.getAudience()) : Optional.empty();
    }

    public List<ScopeDefinition> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(scopes.values()));
    }

    public int size() {
        return scopes.size();
    }
}

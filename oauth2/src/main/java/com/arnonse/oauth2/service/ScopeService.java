package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.ClientCache;
import com.arnonse.oauth2.cache.ScopeCache;
import com.arnonse.oauth2.dto.request.ScopeCreateRequest;
import com.arnonse.oauth2.dto.request.ScopeUpdateRequest;
import com.arnonse.oauth2.entity.OAuthClient;
import com.arnonse.oauth2.entity.ScopeDefinition;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.repository.ScopeDefinitionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class ScopeService {

    private final Optional<ScopeDefinitionRepository> scopeRepo;
    private final ScopeCache scopeCache;
    private final ClientCache clientCache;

    public ScopeService(Optional<ScopeDefinitionRepository> scopeRepo,
                        ScopeCache scopeCache,
                        ClientCache clientCache) {
        this.scopeRepo = scopeRepo;
        this.scopeCache = scopeCache;
        this.clientCache = clientCache;
    }

    public List<ScopeDefinition> getAllScopes() {
        return scopeCache.getAll();
    }

    public ScopeDefinition getScope(String name) {
        return scopeCache.getByName(name)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                        "Scope not found: " + name, HttpStatus.NOT_FOUND));
    }

    public ScopeDefinition createScope(ScopeCreateRequest request, String createdBy) {
        if (scopeCache.getByName(request.name()).isPresent()) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Scope already exists: " + request.name(), HttpStatus.CONFLICT);
        }

        ScopeDefinition scope = new ScopeDefinition();
        scope.setName(request.name());
        scope.setAudience(request.audience());
        scope.setDescription(request.description());
        scope.setCreatedBy(createdBy);

        if (scopeRepo.isPresent()) {
            ScopeDefinition saved = scopeRepo.get().save(scope);
            scopeCache.put(saved);
            return saved;
        } else {
            Instant now = Instant.now();
            scope.setCreatedAt(now);
            scope.setUpdatedAt(now);
            scopeCache.put(scope);
            return scope;
        }
    }

    public ScopeDefinition updateScope(String name, ScopeUpdateRequest request) {
        ScopeDefinition scope;
        if (scopeRepo.isPresent()) {
            scope = scopeRepo.get().findById(name)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Scope not found: " + name, HttpStatus.NOT_FOUND));
        } else {
            scope = scopeCache.getByName(name)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Scope not found: " + name, HttpStatus.NOT_FOUND));
        }

        if (request.audience() != null) {
            scope.setAudience(request.audience());
        }
        if (request.description() != null) {
            scope.setDescription(request.description());
        }

        if (scopeRepo.isPresent()) {
            ScopeDefinition saved = scopeRepo.get().save(scope);
            scopeCache.put(saved);
            return saved;
        } else {
            scope.setUpdatedAt(Instant.now());
            scopeCache.put(scope);
            return scope;
        }
    }

    public void deleteScope(String name) {
        if (scopeCache.getByName(name).isEmpty()) {
            throw new OAuth2Exception(ErrorCode.NOT_FOUND,
                    "Scope not found: " + name, HttpStatus.NOT_FOUND);
        }

        List<String> clientsUsing = new ArrayList<>();
        for (OAuthClient client : clientCache.getAll()) {
            if (client.getScopes() != null && !client.getScopes().isBlank()) {
                Set<String> clientScopes = Set.of(client.getScopes().split("\\s+"));
                if (clientScopes.contains(name)) {
                    clientsUsing.add(client.getClientId());
                }
            }
        }

        if (!clientsUsing.isEmpty()) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Scope is in use by clients: " + String.join(", ", clientsUsing),
                    HttpStatus.CONFLICT);
        }

        if (scopeRepo.isPresent()) {
            scopeRepo.get().deleteById(name);
        }
        scopeCache.remove(name);
    }

    public void validateScopes(String scopesString) {
        if (scopesString == null || scopesString.isBlank()) {
            return;
        }

        String[] scopeTokens = scopesString.split("\\s+");
        List<String> unknown = new ArrayList<>();
        for (String s : scopeTokens) {
            if (scopeCache.getByName(s).isEmpty()) {
                unknown.add(s);
            }
        }

        if (!unknown.isEmpty()) {
            throw new OAuth2Exception(ErrorCode.VALIDATION_ERROR,
                    "Unknown scopes: " + String.join(", ", unknown));
        }
    }
}

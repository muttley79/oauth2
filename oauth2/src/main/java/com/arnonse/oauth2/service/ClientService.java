package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.ClientCache;
import com.arnonse.oauth2.cache.ScopeCache;
import com.arnonse.oauth2.dto.request.ClientCreateRequest;
import com.arnonse.oauth2.dto.request.ClientUpdateRequest;
import com.arnonse.oauth2.entity.OAuthClient;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.repository.OAuthClientRepository;
import com.arnonse.oauth2.service.ScopeService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ClientService {

    private final Optional<OAuthClientRepository> clientRepo;
    private final ClientCache clientCache;
    private final ScopeService scopeService;

    public ClientService(Optional<OAuthClientRepository> clientRepo,
                         ClientCache clientCache,
                         ScopeService scopeService) {
        this.clientRepo = clientRepo;
        this.clientCache = clientCache;
        this.scopeService = scopeService;
    }

    public List<OAuthClient> getAllClients() {
        return clientCache.getAll();
    }

    public OAuthClient getClientById(String id) {
        return clientCache.getById(id)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                        "Client not found: " + id, HttpStatus.NOT_FOUND));
    }

    public OAuthClient createClient(ClientCreateRequest request, String createdBy) {
        if (clientRepo.isPresent() && clientRepo.get().existsByClientId(request.clientId())) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Client already exists with clientId: " + request.clientId(), HttpStatus.CONFLICT);
        }
        if (clientRepo.isEmpty() && clientCache.getByClientId(request.clientId()).isPresent()) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Client already exists with clientId: " + request.clientId(), HttpStatus.CONFLICT);
        }

        scopeService.validateScopes(request.scopes());

        OAuthClient client = new OAuthClient();
        client.setClientId(request.clientId());
        client.setClientName(request.clientName());
        client.setCertFingerprintSha256(request.certFingerprintSha256());
        client.setCertPem(request.certPem());
        client.setScopes(request.scopes());
        client.setEnabled(request.enabled() != null ? request.enabled() : true);
        client.setTokenTtlSeconds(request.tokenTtlSeconds());
        client.setCreatedBy(createdBy);

        if (clientRepo.isPresent()) {
            OAuthClient saved = clientRepo.get().save(client);
            clientCache.put(saved);
            return saved;
        } else {
            // Dev mode: cache only
            client.setId(UUID.randomUUID().toString());
            Instant now = Instant.now();
            client.setCreatedAt(now);
            client.setUpdatedAt(now);
            clientCache.put(client);
            return client;
        }
    }

    public OAuthClient updateClient(String id, ClientUpdateRequest request) {
        OAuthClient client;
        if (clientRepo.isPresent()) {
            client = clientRepo.get().findById(id)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Client not found: " + id, HttpStatus.NOT_FOUND));
        } else {
            client = clientCache.getById(id)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Client not found: " + id, HttpStatus.NOT_FOUND));
        }

        if (request.clientName() != null) {
            client.setClientName(request.clientName());
        }
        if (request.certFingerprintSha256() != null) {
            client.setCertFingerprintSha256(request.certFingerprintSha256());
        }
        if (request.certPem() != null) {
            client.setCertPem(request.certPem());
        }
        if (request.scopes() != null) {
            scopeService.validateScopes(request.scopes());
            client.setScopes(request.scopes());
        }
        if (request.enabled() != null) {
            client.setEnabled(request.enabled());
        }
        if (request.tokenTtlSeconds() != null) {
            client.setTokenTtlSeconds(request.tokenTtlSeconds());
        }

        if (clientRepo.isPresent()) {
            OAuthClient saved = clientRepo.get().save(client);
            clientCache.put(saved);
            return saved;
        } else {
            // Dev mode: cache only
            client.setUpdatedAt(Instant.now());
            clientCache.put(client);
            return client;
        }
    }

    public void deleteClient(String id) {
        if (clientRepo.isPresent()) {
            OAuthClient client = clientRepo.get().findById(id)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Client not found: " + id, HttpStatus.NOT_FOUND));

            clientRepo.get().delete(client);
            clientCache.remove(id);
        } else {
            // Dev mode: cache only
            if (clientCache.getById(id).isEmpty()) {
                throw new OAuth2Exception(ErrorCode.NOT_FOUND,
                        "Client not found: " + id, HttpStatus.NOT_FOUND);
            }
            clientCache.remove(id);
        }
    }
}

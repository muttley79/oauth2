package com.arnonse.oauth2.cache;

import com.arnonse.oauth2.entity.OAuthClient;
import com.arnonse.oauth2.entity.ScopeDefinition;
import com.arnonse.oauth2.entity.ServerSetting;
import com.arnonse.oauth2.entity.SigningKey;
import com.arnonse.oauth2.repository.OAuthClientRepository;
import com.arnonse.oauth2.repository.ScopeDefinitionRepository;
import com.arnonse.oauth2.repository.ServerSettingRepository;
import com.arnonse.oauth2.repository.SigningKeyRepository;
import com.arnonse.oauth2.service.FieldEncryptionService;
import com.arnonse.oauth2.util.KeyPairGenerator;
import com.arnonse.oauth2.util.PemUtils;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.security.KeyPair;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class DataCacheManager {

    private static final Logger log = LoggerFactory.getLogger(DataCacheManager.class);

    private final ClientCache clientCache;
    private final SigningKeyCache signingKeyCache;
    private final SettingCache settingCache;
    private final ScopeCache scopeCache;
    private final Optional<OAuthClientRepository> clientRepo;
    private final Optional<SigningKeyRepository> keyRepo;
    private final Optional<ServerSettingRepository> settingRepo;
    private final Optional<ScopeDefinitionRepository> scopeRepo;
    private final FieldEncryptionService encryptionService;

    @Value("${spring.profiles.active:}")
    private String activeProfile;

    public DataCacheManager(ClientCache clientCache,
                            SigningKeyCache signingKeyCache,
                            SettingCache settingCache,
                            ScopeCache scopeCache,
                            Optional<OAuthClientRepository> clientRepo,
                            Optional<SigningKeyRepository> keyRepo,
                            Optional<ServerSettingRepository> settingRepo,
                            Optional<ScopeDefinitionRepository> scopeRepo,
                            FieldEncryptionService encryptionService) {
        this.clientCache = clientCache;
        this.signingKeyCache = signingKeyCache;
        this.settingCache = settingCache;
        this.scopeCache = scopeCache;
        this.clientRepo = clientRepo;
        this.keyRepo = keyRepo;
        this.settingRepo = settingRepo;
        this.scopeRepo = scopeRepo;
        this.encryptionService = encryptionService;
    }

    @PostConstruct
    public void initialLoad() {
        if (isDevMode()) {
            log.warn("DEV MODE: All data is in-memory only and will be lost on restart");
            seedDevData();
            return;
        }

        log.info("Loading initial data from database into cache...");
        refreshAll();
        log.info("Cache initialized: {} clients, {} signing keys, {} settings, {} scopes",
                clientCache.size(), signingKeyCache.size(), settingCache.size(), scopeCache.size());
    }

    @Scheduled(fixedDelayString = "${oauth2.cache.refresh-interval-ms:30000}")
    public void scheduledRefresh() {
        if (isDevMode()) {
            return;
        }

        try {
            refreshAll();
            log.debug("Cache refreshed from database: {} clients, {} signing keys, {} settings, {} scopes",
                    clientCache.size(), signingKeyCache.size(), settingCache.size(), scopeCache.size());
        } catch (Exception e) {
            String rootMessage = extractRootCauseMessage(e);
            log.warn("Cache refresh from database failed ({}), continuing to serve from in-memory cache",
                    rootMessage);
        }
    }

    public Map<String, Integer> forceReload() {
        if (!isDevMode()) {
            refreshAll();
        }
        return Map.of(
                "clientsLoaded", clientCache.size(),
                "keysLoaded", signingKeyCache.size(),
                "settingsLoaded", settingCache.size(),
                "scopesLoaded", scopeCache.size()
        );
    }

    private void refreshAll() {
        clientRepo.ifPresent(repo -> {
            List<OAuthClient> clients = repo.findAll();
            clientCache.loadAll(clients);
        });

        keyRepo.ifPresent(repo -> {
            List<SigningKey> keys = repo.findAll();
            // Decrypt private keys that are encrypted
            for (SigningKey key : keys) {
                if (key.getEncryptionKeyId() != null && key.getPrivateKeyPem() != null) {
                    try {
                        String decrypted = encryptionService.decrypt(
                                key.getPrivateKeyPem(), key.getEncryptionKeyId());
                        key.setPrivateKeyPem(decrypted);
                    } catch (Exception e) {
                        log.error("Failed to decrypt private key for kid={}, encryptionKeyId={}",
                                key.getKid(), key.getEncryptionKeyId(), e);
                    }
                }
            }
            signingKeyCache.loadAll(keys);
        });

        settingRepo.ifPresent(repo -> {
            List<ServerSetting> settings = repo.findAll();
            settingCache.loadAll(settings);
        });

        scopeRepo.ifPresent(repo -> {
            List<ScopeDefinition> scopes = repo.findAll();
            scopeCache.loadAll(scopes);
        });
    }

    private void seedDevData() {
        // Generate a default signing key
        KeyPair keyPair = KeyPairGenerator.generateRsa2048();
        SigningKey devKey = new SigningKey();
        devKey.setId(UUID.randomUUID().toString());
        devKey.setKid("dev-key-1");
        devKey.setAlgorithm("RS256");
        devKey.setPublicKeyPem(PemUtils.encodePublicKey(keyPair.getPublic()));
        devKey.setPrivateKeyPem(PemUtils.encodePrivateKey(keyPair.getPrivate()));
        devKey.setActive(true);
        devKey.setCreatedBy("dev");
        devKey.setCreatedAt(Instant.now());
        signingKeyCache.loadAll(List.of(devKey));

        // Seed a sample client
        OAuthClient devClient = new OAuthClient();
        devClient.setId(UUID.randomUUID().toString());
        devClient.setClientId("dev-client");
        devClient.setClientName("Dev Test Client");
        devClient.setCertFingerprintSha256("0000000000000000000000000000000000000000000000000000000000000000");
        devClient.setScopes("openid profile");
        devClient.setEnabled(true);
        devClient.setCreatedBy("dev");
        devClient.setCreatedAt(Instant.now());
        devClient.setUpdatedAt(Instant.now());
        clientCache.loadAll(List.of(devClient));

        // Seed default settings
        ServerSetting ttlSetting = new ServerSetting();
        ttlSetting.setKey("default_token_ttl_seconds");
        ttlSetting.setValue("3600");
        ttlSetting.setDescription("Default access token TTL in seconds");
        ttlSetting.setUpdatedAt(Instant.now());
        settingCache.loadAll(List.of(ttlSetting));

        // Seed example scope definitions
        Instant now = Instant.now();
        ScopeDefinition openidScope = new ScopeDefinition();
        openidScope.setName("openid");
        openidScope.setAudience("http://localhost:8080");
        openidScope.setDescription("OpenID Connect scope");
        openidScope.setCreatedBy("dev");
        openidScope.setCreatedAt(now);
        openidScope.setUpdatedAt(now);

        ScopeDefinition profileScope = new ScopeDefinition();
        profileScope.setName("profile");
        profileScope.setAudience("http://localhost:8080");
        profileScope.setDescription("Access to user profile information");
        profileScope.setCreatedBy("dev");
        profileScope.setCreatedAt(now);
        profileScope.setUpdatedAt(now);

        scopeCache.loadAll(List.of(openidScope, profileScope));

        log.info("Dev mode cache seeded: {} clients, {} signing keys, {} settings, {} scopes",
                clientCache.size(), signingKeyCache.size(), settingCache.size(), scopeCache.size());
    }

    private boolean isDevMode() {
        return activeProfile != null && activeProfile.contains("dev");
    }

    private String extractRootCauseMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return message != null ? message : root.getClass().getSimpleName();
    }
}

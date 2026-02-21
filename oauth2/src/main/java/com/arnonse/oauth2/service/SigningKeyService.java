package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.SigningKeyCache;
import com.arnonse.oauth2.dto.request.SigningKeyImportRequest;
import com.arnonse.oauth2.entity.SigningKey;
import com.arnonse.oauth2.exception.ErrorCode;
import com.arnonse.oauth2.exception.OAuth2Exception;
import com.arnonse.oauth2.repository.SigningKeyRepository;
import com.arnonse.oauth2.util.KeyPairGenerator;
import com.arnonse.oauth2.util.PemUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.KeyPair;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SigningKeyService {

    private final Optional<SigningKeyRepository> keyRepo;
    private final SigningKeyCache signingKeyCache;
    private final FieldEncryptionService encryptionService;

    public SigningKeyService(Optional<SigningKeyRepository> keyRepo,
                             SigningKeyCache signingKeyCache,
                             FieldEncryptionService encryptionService) {
        this.keyRepo = keyRepo;
        this.signingKeyCache = signingKeyCache;
        this.encryptionService = encryptionService;
    }

    public List<SigningKey> getAllKeys() {
        return signingKeyCache.getAll();
    }

    public SigningKey getByKid(String kid) {
        return signingKeyCache.getByKid(kid)
                .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                        "Signing key not found: " + kid, HttpStatus.NOT_FOUND));
    }

    @Transactional
    public SigningKey generateKey(String kid, boolean activate, String createdBy) {
        if (keyRepo.isPresent() && keyRepo.get().existsByKid(kid)) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Signing key already exists with kid: " + kid, HttpStatus.CONFLICT);
        }
        if (keyRepo.isEmpty() && signingKeyCache.getByKid(kid).isPresent()) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Signing key already exists with kid: " + kid, HttpStatus.CONFLICT);
        }

        KeyPair keyPair = KeyPairGenerator.generateRsa2048();
        String publicKeyPem = PemUtils.encodePublicKey(keyPair.getPublic());
        String privateKeyPem = PemUtils.encodePrivateKey(keyPair.getPrivate());

        SigningKey key = new SigningKey();
        key.setId(UUID.randomUUID().toString());
        key.setKid(kid);
        key.setAlgorithm("RS256");
        key.setPublicKeyPem(publicKeyPem);
        key.setActive(false);
        key.setCreatedBy(createdBy);
        key.setCreatedAt(Instant.now());

        if (keyRepo.isPresent()) {
            // Encrypt private key before persisting to DB
            String activeKeyId = encryptionService.getActiveKeyId();
            if (activeKeyId != null) {
                key.setPrivateKeyPem(encryptionService.encrypt(privateKeyPem));
                key.setEncryptionKeyId(activeKeyId);
            } else {
                key.setPrivateKeyPem(privateKeyPem);
            }

            if (activate) {
                keyRepo.get().deactivateAll();
                key.setActive(true);
            }
            keyRepo.get().save(key);

            // Build a detached copy with decrypted PEM for the cache.
            // Do NOT modify the managed entity — Hibernate would flush
            // the plain-text PEM back to the DB on the next query.
            SigningKey cached = copyForCache(key, publicKeyPem, privateKeyPem);
            if (activate) {
                signingKeyCache.loadAll(loadAndDecryptAll());
            } else {
                signingKeyCache.put(cached);
            }
        } else {
            // Dev mode: cache only
            key.setPrivateKeyPem(privateKeyPem);
            if (activate) {
                deactivateAllInCache();
                key.setActive(true);
            }
            signingKeyCache.put(key);
        }

        return key;
    }

    @Transactional
    public SigningKey importKey(SigningKeyImportRequest request, String createdBy) {
        if (keyRepo.isPresent() && keyRepo.get().existsByKid(request.kid())) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Signing key already exists with kid: " + request.kid(), HttpStatus.CONFLICT);
        }
        if (keyRepo.isEmpty() && signingKeyCache.getByKid(request.kid()).isPresent()) {
            throw new OAuth2Exception(ErrorCode.CONFLICT,
                    "Signing key already exists with kid: " + request.kid(), HttpStatus.CONFLICT);
        }

        // Validate key format
        try {
            PemUtils.decodePublicKey(request.publicKeyPem());
            PemUtils.decodePrivateKey(request.privateKeyPem());
        } catch (IllegalArgumentException e) {
            throw new OAuth2Exception(ErrorCode.VALIDATION_ERROR,
                    "Invalid PEM key format: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        }

        SigningKey key = new SigningKey();
        key.setId(UUID.randomUUID().toString());
        key.setKid(request.kid());
        key.setAlgorithm("RS256");
        key.setPublicKeyPem(request.publicKeyPem());
        key.setActive(false);
        key.setCreatedBy(createdBy);
        key.setCreatedAt(Instant.now());

        boolean activate = request.active() != null && request.active();

        if (keyRepo.isPresent()) {
            // Encrypt private key before persisting
            String activeKeyId = encryptionService.getActiveKeyId();
            if (activeKeyId != null) {
                key.setPrivateKeyPem(encryptionService.encrypt(request.privateKeyPem()));
                key.setEncryptionKeyId(activeKeyId);
            } else {
                key.setPrivateKeyPem(request.privateKeyPem());
            }

            if (activate) {
                keyRepo.get().deactivateAll();
                key.setActive(true);
            }
            keyRepo.get().save(key);

            // Build a detached copy with decrypted PEM for the cache.
            SigningKey cached = copyForCache(key, request.publicKeyPem(), request.privateKeyPem());
            if (activate) {
                signingKeyCache.loadAll(loadAndDecryptAll());
            } else {
                signingKeyCache.put(cached);
            }
        } else {
            // Dev mode: cache only
            key.setPrivateKeyPem(request.privateKeyPem());
            if (activate) {
                deactivateAllInCache();
                key.setActive(true);
            }
            signingKeyCache.put(key);
        }

        return key;
    }

    @Transactional
    public SigningKey activate(String kid) {
        if (keyRepo.isPresent()) {
            SigningKey key = keyRepo.get().findByKid(kid)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Signing key not found: " + kid, HttpStatus.NOT_FOUND));

            keyRepo.get().deactivateAll();
            key.setActive(true);
            keyRepo.get().save(key);
            signingKeyCache.loadAll(loadAndDecryptAll());
            return signingKeyCache.getByKid(kid).orElse(key);
        } else {
            // Dev mode: cache only
            SigningKey key = signingKeyCache.getByKid(kid)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Signing key not found: " + kid, HttpStatus.NOT_FOUND));
            deactivateAllInCache();
            key.setActive(true);
            signingKeyCache.put(key);
            return key;
        }
    }

    @Transactional
    public void deleteKey(String kid) {
        if (keyRepo.isPresent()) {
            SigningKey key = keyRepo.get().findByKid(kid)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Signing key not found: " + kid, HttpStatus.NOT_FOUND));

            if (key.isActive()) {
                throw new OAuth2Exception(ErrorCode.INVALID_REQUEST,
                        "Cannot delete the active signing key", HttpStatus.BAD_REQUEST);
            }

            keyRepo.get().delete(key);
            signingKeyCache.remove(kid);
        } else {
            // Dev mode: cache only
            SigningKey key = signingKeyCache.getByKid(kid)
                    .orElseThrow(() -> new OAuth2Exception(ErrorCode.NOT_FOUND,
                            "Signing key not found: " + kid, HttpStatus.NOT_FOUND));

            if (key.isActive()) {
                throw new OAuth2Exception(ErrorCode.INVALID_REQUEST,
                        "Cannot delete the active signing key", HttpStatus.BAD_REQUEST);
            }
            signingKeyCache.remove(kid);
        }
    }

    private List<SigningKey> loadAndDecryptAll() {
        List<SigningKey> keys = keyRepo.get().findAll();
        // Return detached copies so Hibernate never flushes decrypted PEM to DB
        List<SigningKey> decrypted = new ArrayList<>(keys.size());
        for (SigningKey key : keys) {
            String privateKeyPem = key.getPrivateKeyPem();
            if (key.getEncryptionKeyId() != null && privateKeyPem != null) {
                privateKeyPem = encryptionService.decrypt(privateKeyPem, key.getEncryptionKeyId());
            }
            decrypted.add(copyForCache(key, key.getPublicKeyPem(), privateKeyPem));
        }
        return decrypted;
    }

    private void deactivateAllInCache() {
        for (SigningKey k : signingKeyCache.getAll()) {
            if (k.isActive()) {
                k.setActive(false);
                signingKeyCache.put(k);
            }
        }
    }

    /**
     * Creates a detached copy of a signing key with decrypted PEM values,
     * safe to put into the cache without Hibernate flushing changes back to DB.
     */
    private SigningKey copyForCache(SigningKey managed, String publicKeyPem, String privateKeyPem) {
        SigningKey copy = new SigningKey();
        copy.setId(managed.getId());
        copy.setKid(managed.getKid());
        copy.setAlgorithm(managed.getAlgorithm());
        copy.setPublicKeyPem(publicKeyPem);
        copy.setPrivateKeyPem(privateKeyPem);
        copy.setActive(managed.isActive());
        copy.setCreatedBy(managed.getCreatedBy());
        copy.setCreatedAt(managed.getCreatedAt());
        copy.setExpiresAt(managed.getExpiresAt());
        // No encryptionKeyId — cache holds decrypted values
        return copy;
    }
}

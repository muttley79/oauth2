package com.cal.oauth2.service;

import com.cal.oauth2.config.EncryptionProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class FieldEncryptionService {

    private static final Logger log = LoggerFactory.getLogger(FieldEncryptionService.class);
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final EncryptionProperties properties;
    private final Map<String, SecretKey> keyMap = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();

    public FieldEncryptionService(EncryptionProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        Map<String, String> keys = properties.getKeys();
        if (keys == null || keys.isEmpty()) {
            log.warn("No encryption keys configured under oauth2.encryption.keys");
            return;
        }

        for (Map.Entry<String, String> entry : keys.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            byte[] decoded = Base64.getDecoder().decode(entry.getValue());
            SecretKey secretKey = new SecretKeySpec(decoded, "AES");
            keyMap.put(entry.getKey(), secretKey);
        }

        String activeId = properties.getActiveKeyId();
        if (activeId != null && !keyMap.containsKey(activeId)) {
            throw new IllegalStateException(
                    "Active encryption key ID '" + activeId + "' not found in configured keys");
        }

        log.info("Loaded {} encryption key(s), active key: {}", keyMap.size(), activeId);
    }

    public String encrypt(String plaintext) {
        String activeKeyId = getActiveKeyId();
        if (activeKeyId == null) {
            throw new IllegalStateException("No active encryption key configured");
        }

        SecretKey key = keyMap.get(activeKeyId);
        if (key == null) {
            throw new IllegalStateException("Active encryption key not found: " + activeKeyId);
        }

        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Prepend IV to ciphertext
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("Encryption failed", e);
        }
    }

    public String decrypt(String ciphertextBase64, String kid) {
        SecretKey key = keyMap.get(kid);
        if (key == null) {
            throw new IllegalStateException("Encryption key not found for kid: " + kid);
        }

        try {
            byte[] combined = Base64.getDecoder().decode(ciphertextBase64);

            byte[] iv = new byte[GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);

            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH, iv));

            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Decryption failed for kid: " + kid, e);
        }
    }

    public String getActiveKeyId() {
        return properties.getActiveKeyId();
    }
}

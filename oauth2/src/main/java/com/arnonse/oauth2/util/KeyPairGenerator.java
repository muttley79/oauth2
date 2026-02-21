package com.arnonse.oauth2.util;

import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;

public final class KeyPairGenerator {

    private KeyPairGenerator() {}

    public static KeyPair generateRsa2048() {
        try {
            java.security.KeyPairGenerator generator = java.security.KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA algorithm not available", e);
        }
    }
}

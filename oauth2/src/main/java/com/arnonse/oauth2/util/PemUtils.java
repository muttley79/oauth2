package com.arnonse.oauth2.util;

import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.util.io.pem.PemObject;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.security.Key;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class PemUtils {

    private PemUtils() {}

    public static String toPem(Key key, String type) {
        try (StringWriter sw = new StringWriter();
             JcaPEMWriter writer = new JcaPEMWriter(sw)) {
            writer.writeObject(new PemObject(type, key.getEncoded()));
            writer.flush();
            return sw.toString();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to encode key to PEM", e);
        }
    }

    public static String encodePublicKey(PublicKey key) {
        return toPem(key, "PUBLIC KEY");
    }

    public static String encodePrivateKey(PrivateKey key) {
        return toPem(key, "PRIVATE KEY");
    }

    public static PublicKey decodePublicKey(String pem) {
        try {
            byte[] encoded = decodePemBytes(pem);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(encoded);
            return KeyFactory.getInstance("RSA").generatePublic(spec);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalArgumentException("Failed to decode public key from PEM", e);
        }
    }

    public static PrivateKey decodePrivateKey(String pem) {
        try {
            byte[] encoded = decodePemBytes(pem);
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(encoded);
            return KeyFactory.getInstance("RSA").generatePrivate(spec);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalArgumentException("Failed to decode private key from PEM", e);
        }
    }

    private static byte[] decodePemBytes(String pem) {
        String base64 = pem
                .replaceAll("-----BEGIN [A-Z ]+-----", "")
                .replaceAll("-----END [A-Z ]+-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }
}

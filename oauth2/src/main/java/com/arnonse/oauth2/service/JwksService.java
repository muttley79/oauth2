package com.arnonse.oauth2.service;

import com.arnonse.oauth2.cache.SigningKeyCache;
import com.arnonse.oauth2.dto.response.JwksResponse;
import com.arnonse.oauth2.entity.SigningKey;
import com.arnonse.oauth2.util.PemUtils;
import org.springframework.stereotype.Service;

import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class JwksService {

    private final SigningKeyCache signingKeyCache;

    public JwksService(SigningKeyCache signingKeyCache) {
        this.signingKeyCache = signingKeyCache;
    }

    public JwksResponse getJwks() {
        List<Map<String, Object>> keys = signingKeyCache.getAll().stream()
                .map(this::toJwk)
                .toList();
        return new JwksResponse(keys);
    }

    private Map<String, Object> toJwk(SigningKey signingKey) {
        RSAPublicKey publicKey = (RSAPublicKey) PemUtils.decodePublicKey(signingKey.getPublicKeyPem());
        Map<String, Object> jwk = new LinkedHashMap<>();
        jwk.put("kty", "RSA");
        jwk.put("kid", signingKey.getKid());
        jwk.put("use", "sig");
        jwk.put("alg", signingKey.getAlgorithm());
        jwk.put("n", Base64.getUrlEncoder().withoutPadding().encodeToString(publicKey.getModulus().toByteArray()));
        jwk.put("e", Base64.getUrlEncoder().withoutPadding().encodeToString(publicKey.getPublicExponent().toByteArray()));
        return jwk;
    }
}

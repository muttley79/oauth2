package com.arnonse.oauth2.repository;

import com.arnonse.oauth2.entity.OAuthClient;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OAuthClientRepository extends JpaRepository<OAuthClient, String> {

    Optional<OAuthClient> findByClientId(String clientId);

    Optional<OAuthClient> findByCertFingerprintSha256(String fingerprint);

    boolean existsByClientId(String clientId);
}

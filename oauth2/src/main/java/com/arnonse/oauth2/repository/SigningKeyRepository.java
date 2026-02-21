package com.arnonse.oauth2.repository;

import com.arnonse.oauth2.entity.SigningKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface SigningKeyRepository extends JpaRepository<SigningKey, String> {

    Optional<SigningKey> findByKid(String kid);

    Optional<SigningKey> findByActiveTrue();

    boolean existsByKid(String kid);

    @Modifying
    @Query("UPDATE SigningKey k SET k.active = false WHERE k.active = true")
    void deactivateAll();
}

package com.arnonse.oauth2.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "OAUTH_CLIENT")
public class OAuthClient {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "client_id", nullable = false, unique = true)
    private String clientId;

    @Column(name = "client_name", nullable = false)
    private String clientName;

    @Column(name = "cert_fingerprint_sha256", nullable = false, length = 150)
    private String certFingerprintSha256;

    @Column(name = "cert_pem", columnDefinition = "CLOB")
    private String certPem;

    @Column(name = "scopes", length = 1000)
    private String scopes;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "token_ttl_seconds")
    private Integer tokenTtlSeconds;

    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID().toString();
        }
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getCertFingerprintSha256() { return certFingerprintSha256; }
    public void setCertFingerprintSha256(String certFingerprintSha256) {
        this.certFingerprintSha256 = certFingerprintSha256 != null
                ? certFingerprintSha256.replaceAll("[: ]", "").toLowerCase()
                : null;
    }

    public String getCertPem() { return certPem; }
    public void setCertPem(String certPem) { this.certPem = certPem; }

    public String getScopes() { return scopes; }
    public void setScopes(String scopes) { this.scopes = scopes; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Integer getTokenTtlSeconds() { return tokenTtlSeconds; }
    public void setTokenTtlSeconds(Integer tokenTtlSeconds) { this.tokenTtlSeconds = tokenTtlSeconds; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

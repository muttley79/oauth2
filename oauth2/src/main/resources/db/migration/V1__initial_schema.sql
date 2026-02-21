CREATE TABLE OAUTH_CLIENT (
    id              VARCHAR2(36)    NOT NULL,
    client_id       VARCHAR2(255)   NOT NULL,
    client_name     VARCHAR2(255)   NOT NULL,
    cert_fingerprint_sha256 VARCHAR2(150) NOT NULL,
    scopes          VARCHAR2(1000),
    enabled         NUMBER(1)       DEFAULT 1 NOT NULL,
    token_ttl_seconds NUMBER(10),
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT SYSTIMESTAMP NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_oauth_client PRIMARY KEY (id),
    CONSTRAINT uk_oauth_client_client_id UNIQUE (client_id)
);

CREATE TABLE SIGNING_KEY (
    id              VARCHAR2(36)    NOT NULL,
    kid             VARCHAR2(255)   NOT NULL,
    algorithm       VARCHAR2(10)    DEFAULT 'RS256' NOT NULL,
    public_key_pem  CLOB            NOT NULL,
    private_key_pem CLOB            NOT NULL,
    active          NUMBER(1)       DEFAULT 0 NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE DEFAULT SYSTIMESTAMP NOT NULL,
    expires_at      TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_signing_key PRIMARY KEY (id),
    CONSTRAINT uk_signing_key_kid UNIQUE (kid)
);

CREATE TABLE SERVER_SETTING (
    setting_key     VARCHAR2(255)   NOT NULL,
    setting_value   VARCHAR2(1000)  NOT NULL,
    description     VARCHAR2(2000),
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_server_setting PRIMARY KEY (setting_key)
);

-- Seed default settings
INSERT INTO SERVER_SETTING (setting_key, setting_value, description, updated_at)
VALUES ('default_token_ttl_seconds', '3600', 'Default access token TTL in seconds', SYSTIMESTAMP);

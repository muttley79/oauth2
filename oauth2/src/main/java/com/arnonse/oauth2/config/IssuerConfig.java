package com.arnonse.oauth2.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;

@Component
public class IssuerConfig {

    private static final Logger log = LoggerFactory.getLogger(IssuerConfig.class);

    @Value("${oauth2.issuer:}")
    private String configuredIssuer;

    @Value("${server.ssl.enabled:false}")
    private boolean sslEnabled;

    @Value("${server.port:8443}")
    private int serverPort;

    private String issuer;

    @PostConstruct
    public void init() {
        if (configuredIssuer != null && !configuredIssuer.isBlank()) {
            issuer = configuredIssuer;
            log.info("Using configured issuer: {}", issuer);
        } else {
            String scheme = sslEnabled ? "https" : "http";
            String hostname;
            try {
                hostname = InetAddress.getLocalHost().getCanonicalHostName();
            } catch (Exception e) {
                hostname = "localhost";
                log.warn("Could not resolve hostname, falling back to 'localhost'");
            }
            issuer = scheme + "://" + hostname + ":" + serverPort;
            log.info("Auto-detected issuer: {}", issuer);
        }
    }

    public String getIssuer() {
        return issuer;
    }
}

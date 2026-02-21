package com.arnonse.oauth2.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.ldap.core.support.LdapContextSource;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.util.HashMap;
import java.util.Map;

@Configuration
@Profile("!dev")
public class LdapConfig {

    private static final Logger log = LoggerFactory.getLogger(LdapConfig.class);

    @Value("${oauth2.ldap.url}")
    private String ldapUrl;

    @Value("${oauth2.ldap.base-dn}")
    private String baseDn;

    @Value("${oauth2.ldap.bind-dn:}")
    private String bindDn;

    @Value("${oauth2.ldap.bind-password:}")
    private String bindPassword;

    @Value("${oauth2.ldap.trust-store:}")
    private String trustStore;

    @Value("${oauth2.ldap.trust-store-password:}")
    private String trustStorePassword;

    @Value("${oauth2.ldap.trust-store-type:PKCS12}")
    private String trustStoreType;

    @Bean
    public LdapContextSource ldapContextSource() throws Exception {
        LdapContextSource source = new LdapContextSource();
        source.setUrl(ldapUrl);
        source.setBase(baseDn);
        if (bindDn != null && !bindDn.isBlank()) {
            source.setUserDn(bindDn);
            source.setPassword(bindPassword);
        }

        if (trustStore != null && !trustStore.isBlank()) {
            log.info("Configuring LDAPS trust store: {}", trustStore);
            KeyStore ks = KeyStore.getInstance(trustStoreType);
            char[] password = trustStorePassword != null && !trustStorePassword.isBlank()
                    ? trustStorePassword.toCharArray() : null;
            try (FileInputStream fis = new FileInputStream(trustStore)) {
                ks.load(fis, password);
            }
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(ks);
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, tmf.getTrustManagers(), null);

            LdapSslSocketFactory.setDelegate(sslContext.getSocketFactory());
            Map<String, Object> env = new HashMap<>();
            env.put("java.naming.ldap.factory.socket", LdapSslSocketFactory.class.getName());
            source.setBaseEnvironmentProperties(env);
        }

        source.afterPropertiesSet();
        return source;
    }
}

package com.cal.oauth2.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.ldap.query.LdapQueryBuilder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class LdapAuthService {

    private static final Logger log = LoggerFactory.getLogger(LdapAuthService.class);

    private final Optional<LdapContextSource> contextSource;
    private final String userSearchBase;
    private final String userSearchFilter;
    private final boolean devMode;

    public LdapAuthService(Optional<LdapContextSource> contextSource,
                           @Value("${oauth2.ldap.user-search-base}") String userSearchBase,
                           @Value("${oauth2.ldap.user-search-filter}") String userSearchFilter,
                           @Value("${oauth2.ldap.dev-mode:false}") boolean devMode) {
        this.contextSource = contextSource;
        this.userSearchBase = userSearchBase;
        this.userSearchFilter = userSearchFilter;
        this.devMode = devMode;
    }

    public boolean authenticate(String username, String password) {
        if (devMode) {
            log.warn("DEV MODE: LDAP authentication bypassed for user: {}", username);
            return true;
        }

        if (contextSource.isEmpty()) {
            log.error("LDAP context source not available");
            return false;
        }

        try {
            // Extract the attribute name from the filter pattern, e.g. "(uid={0})" -> "uid"
            String attrName = userSearchFilter.replaceAll("[^a-zA-Z]", "")
                    .replace("0", "");

            LdapTemplate ldapTemplate = new LdapTemplate(contextSource.get());
            ldapTemplate.afterPropertiesSet();

            // In spring-ldap 3.x, authenticate() returns void and throws on failure
            ldapTemplate.authenticate(
                    LdapQueryBuilder.query()
                            .base(userSearchBase)
                            .where(attrName).is(username),
                    password);
            return true;
        } catch (Exception e) {
            log.warn("LDAP authentication failed for user: {}", username, e);
            return false;
        }
    }
}

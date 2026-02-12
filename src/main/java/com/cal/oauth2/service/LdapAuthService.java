package com.cal.oauth2.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.core.AttributesMapper;
import org.springframework.ldap.core.LdapTemplate;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.ldap.query.LdapQueryBuilder;
import org.springframework.stereotype.Service;

import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class LdapAuthService {

    private static final Logger log = LoggerFactory.getLogger(LdapAuthService.class);

    private final Optional<LdapContextSource> contextSource;
    private final String userSearchBase;
    private final Set<String> requiredGroupDns;
    private final boolean devMode;

    public LdapAuthService(Optional<LdapContextSource> contextSource,
                           @Value("${oauth2.ldap.user-search-base:}") String userSearchBase,
                           @Value("${oauth2.ldap.required-group-dns:}") List<String> requiredGroupDns,
                           @Value("${oauth2.ldap.dev-mode:false}") boolean devMode) {
        this.contextSource = contextSource;
        this.userSearchBase = userSearchBase;
        this.requiredGroupDns = requiredGroupDns.stream()
                .filter(s -> !s.isBlank())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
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
            LdapTemplate ldapTemplate = new LdapTemplate(contextSource.get());
            ldapTemplate.afterPropertiesSet();

            log.debug("LDAP authenticate: base='{}', contextBase='{}', filter='(sAMAccountName={})'",
                    userSearchBase, contextSource.get().getBaseLdapPathAsString(), username);

            ldapTemplate.authenticate(
                    LdapQueryBuilder.query()
                            .base(userSearchBase)
                            .where("sAMAccountName").is(username),
                    password);

            if (!requiredGroupDns.isEmpty()) {
                if (!isMemberOfAnyGroup(username, ldapTemplate)) {
                    log.warn("LDAP authentication succeeded but user '{}' is not a member of any required group: {}",
                            username, requiredGroupDns);
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.warn("LDAP authentication failed for user '{}': {}", username, extractMessage(e));
            return false;
        }
    }

    private boolean isMemberOfAnyGroup(String username, LdapTemplate ldapTemplate) {
        List<String[]> results = ldapTemplate.search(
                LdapQueryBuilder.query()
                        .base(userSearchBase)
                        .attributes("memberOf")
                        .where("sAMAccountName").is(username),
                (AttributesMapper<String[]>) attrs -> {
                    Attribute memberOf = attrs.get("memberOf");
                    if (memberOf == null) {
                        return new String[0];
                    }
                    try {
                        String[] groups = new String[memberOf.size()];
                        for (int i = 0; i < memberOf.size(); i++) {
                            groups[i] = (String) memberOf.get(i);
                        }
                        return groups;
                    } catch (NamingException e) {
                        return new String[0];
                    }
                });

        if (results.isEmpty()) {
            log.warn("User '{}' not found in LDAP during group membership check", username);
            return false;
        }

        for (String[] groups : results) {
            for (String group : groups) {
                if (requiredGroupDns.contains(group.toLowerCase())) {
                    return true;
                }
            }
        }
        return false;
    }

    private String extractMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return message != null ? message : root.getClass().getSimpleName();
    }
}

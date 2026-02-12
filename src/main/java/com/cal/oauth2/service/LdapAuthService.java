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
import javax.naming.directory.Attributes;
import java.util.ArrayList;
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

    /**
     * Authenticates the user and returns their display name on success, or empty on failure.
     */
    public Optional<String> authenticate(String username, String password) {
        if (devMode) {
            log.warn("DEV MODE: LDAP authentication bypassed for user: {}", username);
            return Optional.of(username);
        }

        if (contextSource.isEmpty()) {
            log.error("LDAP context source not available");
            return Optional.empty();
        }

        try {
            LdapTemplate ldapTemplate = new LdapTemplate(contextSource.get());
            ldapTemplate.setIgnorePartialResultException(true);
            ldapTemplate.afterPropertiesSet();

            log.debug("LDAP authenticate: base='{}', contextBase='{}', filter='(sAMAccountName={})'",
                    userSearchBase, contextSource.get().getBaseLdapPathAsString(), username);

            ldapTemplate.authenticate(
                    LdapQueryBuilder.query()
                            .base(userSearchBase)
                            .where("sAMAccountName").is(username),
                    password);
        } catch (Exception e) {
            log.warn("LDAP authentication failed for user '{}': {}", username, extractMessage(e));
            return Optional.empty();
        }

        // Authentication succeeded — look up display name and group membership
        try {
            LdapTemplate ldapTemplate = new LdapTemplate(contextSource.get());
            ldapTemplate.setIgnorePartialResultException(true);
            ldapTemplate.afterPropertiesSet();

            LdapUserInfo userInfo = lookupUserInfo(username, ldapTemplate);

            if (!requiredGroupDns.isEmpty()) {
                if (userInfo == null || !hasRequiredGroup(userInfo.groups)) {
                    log.warn("LDAP authentication succeeded but user '{}' is not a member of any required group: {}",
                            username, requiredGroupDns);
                    return Optional.empty();
                }
            }

            String displayName = userInfo != null && userInfo.displayName != null
                    ? userInfo.displayName : username;
            return Optional.of(displayName);
        } catch (Exception e) {
            log.warn("LDAP user info lookup failed for '{}' (login will proceed): {}", username, extractMessage(e));
            return Optional.of(username);
        }
    }

    private LdapUserInfo lookupUserInfo(String username, LdapTemplate ldapTemplate) {
        List<LdapUserInfo> results = ldapTemplate.search(
                LdapQueryBuilder.query()
                        .base(userSearchBase)
                        .attributes("displayName", "cn", "memberOf")
                        .where("sAMAccountName").is(username),
                (AttributesMapper<LdapUserInfo>) attrs -> {
                    String displayName = getStringAttribute(attrs, "displayName");
                    if (displayName == null) {
                        displayName = getStringAttribute(attrs, "cn");
                    }
                    List<String> groups = getMultiValueAttribute(attrs, "memberOf");
                    return new LdapUserInfo(displayName, groups);
                });

        return results.isEmpty() ? null : results.getFirst();
    }

    private boolean hasRequiredGroup(List<String> userGroups) {
        for (String group : userGroups) {
            if (requiredGroupDns.contains(group.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private String getStringAttribute(Attributes attrs, String name) {
        try {
            Attribute attr = attrs.get(name);
            return attr != null ? (String) attr.get() : null;
        } catch (NamingException e) {
            return null;
        }
    }

    private List<String> getMultiValueAttribute(Attributes attrs, String name) {
        try {
            Attribute attr = attrs.get(name);
            if (attr == null) {
                return List.of();
            }
            List<String> values = new ArrayList<>(attr.size());
            for (int i = 0; i < attr.size(); i++) {
                values.add((String) attr.get(i));
            }
            return values;
        } catch (NamingException e) {
            return List.of();
        }
    }

    private String extractMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String message = root.getMessage();
        return message != null ? message : root.getClass().getSimpleName();
    }

    private record LdapUserInfo(String displayName, List<String> groups) {}
}

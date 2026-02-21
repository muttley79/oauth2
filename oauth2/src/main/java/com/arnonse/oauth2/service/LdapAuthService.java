package com.arnonse.oauth2.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ldap.core.DirContextOperations;
import org.springframework.ldap.core.support.LdapContextSource;
import org.springframework.security.ldap.SpringSecurityLdapTemplate;
import org.springframework.stereotype.Service;

import javax.naming.directory.DirContext;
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
    private final String userSearchFilter;
    private final Set<String> requiredGroupDns;
    private final boolean devMode;

    public LdapAuthService(Optional<LdapContextSource> contextSource,
                           @Value("${oauth2.ldap.user-search-base:}") String userSearchBase,
                           @Value("${oauth2.ldap.user-search-filter:(sAMAccountName={0})}") String userSearchFilter,
                           @Value("${oauth2.ldap.required-group-dns:}") List<String> requiredGroupDns,
                           @Value("${oauth2.ldap.dev-mode:false}") boolean devMode) {
        this.contextSource = contextSource;
        this.userSearchFilter = userSearchFilter;
        this.requiredGroupDns = requiredGroupDns.stream()
                .filter(s -> !s.isBlank())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        this.devMode = devMode;

        // user-search-base must be relative to base-dn. If someone configures the
        // full DN (e.g. "cn=Users,dc=example,dc=com" when base-dn is "dc=example,dc=com"),
        // strip the base-dn suffix automatically so the search works correctly.
        String baseDn = contextSource.map(LdapContextSource::getBaseLdapPathAsString).orElse("");
        if (!baseDn.isEmpty() && !userSearchBase.isEmpty()
                && userSearchBase.toLowerCase().endsWith("," + baseDn.toLowerCase())) {
            this.userSearchBase = userSearchBase.substring(0,
                    userSearchBase.length() - baseDn.length() - 1);
            log.info("Adjusted user-search-base from '{}' to '{}' (stripped base-dn suffix)",
                    userSearchBase, this.userSearchBase);
        } else {
            this.userSearchBase = userSearchBase;
        }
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

        LdapContextSource source = contextSource.get();

        log.debug("LDAP authenticate: searchBase='{}', contextBase='{}', filter='{}'",
                userSearchBase, source.getBaseLdapPathAsString(), userSearchFilter);

        // 1. Search for user entry (using service account)
        DirContextOperations userEntry;
        try {
            SpringSecurityLdapTemplate template = new SpringSecurityLdapTemplate(source);
            template.setIgnorePartialResultException(true);
            template.afterPropertiesSet();
            userEntry = template.searchForSingleEntry(userSearchBase, userSearchFilter, new String[]{username});
        } catch (Exception e) {
            log.warn("LDAP user search failed for '{}': {}", username, extractMessage(e));
            return Optional.empty();
        }

        // 2. Authenticate by binding as the user
        String userDn = userEntry.getDn().toString();
        String fullDn = userDn.isEmpty()
                ? source.getBaseLdapPathAsString()
                : userDn + "," + source.getBaseLdapPathAsString();
        try {
            DirContext authCtx = source.getContext(fullDn, password);
            authCtx.close();
        } catch (Exception e) {
            log.warn("LDAP bind failed for user '{}' (dn={}): {}", username, fullDn, extractMessage(e));
            return Optional.empty();
        }

        // 3. Extract display name and group membership from the search result
        String displayName = userEntry.getStringAttribute("displayName");
        if (displayName == null) {
            displayName = userEntry.getStringAttribute("cn");
        }
        if (displayName == null) {
            displayName = username;
        }

        if (!requiredGroupDns.isEmpty()) {
            String[] memberOf = userEntry.getStringAttributes("memberOf");
            List<String> groups = memberOf != null ? List.of(memberOf) : List.of();
            if (!hasRequiredGroup(groups)) {
                log.warn("LDAP authentication succeeded but user '{}' is not a member of any required group: {}",
                        username, requiredGroupDns);
                return Optional.empty();
            }
        }

        return Optional.of(displayName);
    }

    private boolean hasRequiredGroup(List<String> userGroups) {
        for (String group : userGroups) {
            if (requiredGroupDns.contains(group.toLowerCase())) {
                return true;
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

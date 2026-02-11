package com.cal.oauth2.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.ldap.core.support.LdapContextSource;

@Configuration
@Profile("!dev")
public class LdapConfig {

    @Value("${spring.ldap.urls}")
    private String ldapUrl;

    @Value("${spring.ldap.base}")
    private String baseDn;

    @Value("${spring.ldap.username:}")
    private String bindDn;

    @Value("${spring.ldap.password:}")
    private String bindPassword;

    @Bean
    public LdapContextSource ldapContextSource() {
        LdapContextSource source = new LdapContextSource();
        source.setUrl(ldapUrl);
        source.setBase(baseDn);
        if (bindDn != null && !bindDn.isBlank()) {
            source.setUserDn(bindDn);
            source.setPassword(bindPassword);
        }
        source.afterPropertiesSet();
        return source;
    }
}

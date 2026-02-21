package com.arnonse.oauth2ui;

import com.arnonse.oauth2ui.config.BackendConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(BackendConfig.class)
public class OAuth2UiApplication {

    public static void main(String[] args) {
        SpringApplication.run(OAuth2UiApplication.class, args);
    }
}

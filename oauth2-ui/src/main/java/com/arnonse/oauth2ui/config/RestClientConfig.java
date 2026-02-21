package com.arnonse.oauth2ui.config;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.io.HttpClientConnectionManager;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.core5.ssl.SSLContextBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.File;
import java.time.Duration;
import javax.net.ssl.SSLContext;

@Configuration
public class RestClientConfig {

    private static final Logger log = LoggerFactory.getLogger(RestClientConfig.class);

    @Bean
    public RestClient proxyRestClient(BackendConfig config) throws Exception {
        HttpComponentsClientHttpRequestFactory requestFactory;

        if (config.getTrustStore() != null && !config.getTrustStore().isBlank()) {
            log.info("Configuring proxy trust store: {}", config.getTrustStore());
            char[] password = config.getTrustStorePassword() != null && !config.getTrustStorePassword().isBlank()
                    ? config.getTrustStorePassword().toCharArray() : null;

            SSLContext sslContext = SSLContextBuilder.create()
                    .setKeyStoreType(config.getTrustStoreType())
                    .loadTrustMaterial(new File(config.getTrustStore()), password)
                    .build();

            var sslSocketFactory = SSLConnectionSocketFactoryBuilder.create()
                    .setSslContext(sslContext)
                    .build();

            HttpClientConnectionManager connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
                    .setSSLSocketFactory(sslSocketFactory)
                    .build();

            CloseableHttpClient httpClient = HttpClients.custom()
                    .setConnectionManager(connectionManager)
                    .build();

            requestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);
        } else {
            requestFactory = new HttpComponentsClientHttpRequestFactory();
        }

        requestFactory.setConnectTimeout(Duration.ofMillis(config.getConnectTimeoutMs()));
        requestFactory.setReadTimeout(Duration.ofMillis(config.getReadTimeoutMs()));

        return RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }
}

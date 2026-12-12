package com.winwin.auth.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
class DataApiClientConfig {
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Bean
    RestClient dataApiRestClient(RestClient.Builder builder, Environment env,
                                 @Value("${data-api.url}") String baseUrl,
                                 @Value("${data-api.connect-timeout}") Duration connectTimeout,
                                 @Value("${data-api.read-timeout}") Duration readTimeout) {
        String token = env.getRequiredProperty("INTERNAL_TOKEN");
        if (token.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must not be blank");
        }
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return builder.baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader(INTERNAL_TOKEN_HEADER, token).build();
    }
}

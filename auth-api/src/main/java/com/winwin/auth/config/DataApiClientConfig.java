package com.winwin.auth.config;

import com.winwin.auth.client.DataApiClient;
import com.winwin.auth.client.JsonHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
class DataApiClientConfig {
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Bean
    DataApiClient dataApiClient(RestClient.Builder builder, Environment env,
                                @Value("${data-api.url}") String baseUrl,
                                @Value("${data-api.connect-timeout}") Duration connectTimeout,
                                @Value("${data-api.read-timeout}") Duration readTimeout) {
        String token = env.getRequiredProperty("INTERNAL_TOKEN");
        if (token.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must not be blank");
        }
        var settings = ClientHttpRequestFactorySettings.defaults()
                .withTimeouts(connectTimeout, readTimeout)
                .withRedirects(ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW);
        // Resolve relative endpoints beneath the configured service path.
        String serviceBase = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        var transport = builder.clone().baseUrl(serviceBase)
                .defaultHeader(INTERNAL_TOKEN_HEADER, token)
                .requestFactory(ClientHttpRequestFactoryBuilder.simple().build(settings));
        return new DataApiClient(new JsonHttpClient(transport));
    }
}

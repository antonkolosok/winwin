package com.winwin.auth.config;

import com.winwin.auth.client.JsonHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

@Configuration
class DataApiClientConfig {
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";

    @Bean
    JsonHttpClient dataApiHttpClient(RestClient.Builder builder, Environment env,
                                     @Value("${data-api.url}") String baseUrl,
                                     @Value("${data-api.connect-timeout}") Duration connectTimeout,
                                     @Value("${data-api.read-timeout}") Duration readTimeout) {
        String token = env.getRequiredProperty("INTERNAL_TOKEN");
        if (token.isBlank()) {
            throw new IllegalStateException("INTERNAL_TOKEN must not be blank");
        }
        URI origin = URI.create(baseUrl).resolve("/");
        var allowedOrigins = new HashSet<>(Set.of(origin));
        int defaultPort = "https".equalsIgnoreCase(origin.getScheme()) ? 443 : 80;
        if (origin.getHost() != null && (origin.getPort() == -1 || origin.getPort() == defaultPort)) {
            int alternatePort = origin.getPort() == -1 ? defaultPort : -1;
            allowedOrigins.add(UriComponentsBuilder.fromUri(origin).port(alternatePort).build(true).toUri());
        }
        var settings = ClientHttpRequestFactorySettings.defaults()
                .withTimeouts(connectTimeout, readTimeout)
                .withRedirects(ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW);
        // Resolve relative endpoints beneath the configured service path.
        String serviceBase = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        builder.baseUrl(serviceBase)
                .requestFactory(ClientHttpRequestFactoryBuilder.simple().build(settings))
                .requestInitializer(request -> {
                    if (!allowedOrigins.contains(request.getURI().resolve("/"))) {
                        throw new IllegalArgumentException("URL must target the configured data API");
                    }
                    request.getHeaders().set(INTERNAL_TOKEN_HEADER, token);
                });
        return new JsonHttpClient(builder);
    }
}

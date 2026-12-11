package com.winwin.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

@Component
class DataApiClient {
    private final RestClient client;

    DataApiClient(RestClient.Builder builder, Environment env,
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
        client = builder.baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader("X-Internal-Token", token).build();
    }

    record Result(String result) {}

    Result transform(String text) {
        Result response = client.post().uri("/api/transform")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("text", text))
                .retrieve()
                .onStatus(status -> status.value() != 200, (request, reply) -> {
                    throw new RestClientException("Data service rejected transformation");
                })
                .body(Result.class);
        if (response == null || response.result() == null) {
            throw new RestClientException("Missing transformation result");
        }
        return response;
    }
}

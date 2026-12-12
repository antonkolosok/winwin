package com.winwin.auth.client;

import com.winwin.auth.dto.TextRequest;
import com.winwin.auth.dto.TransformResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class DataApiClient {
    private final RestClient client;

    public DataApiClient(RestClient.Builder builder, Environment env,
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

    public TransformResponse transform(String text) {
        TransformResponse response = client.post().uri("/api/transform")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new TextRequest(text))
                .retrieve()
                .onStatus(status -> status.value() != 200, (request, reply) -> {
                    throw new RestClientException("Data service rejected transformation");
                })
                .body(TransformResponse.class);
        if (response == null || response.getResult() == null) {
            throw new RestClientException("Missing transformation result");
        }
        return response;
    }
}

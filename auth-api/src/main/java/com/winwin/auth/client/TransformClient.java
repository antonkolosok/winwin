package com.winwin.auth.client;

import com.winwin.auth.dto.TextRequest;
import com.winwin.auth.dto.TransformResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class TransformClient {
    private static final String TRANSFORM_PATH = "/api/transform";

    private final RestClient client;

    public TransformClient(@Qualifier("dataApiRestClient") RestClient client) {
        this.client = client;
    }

    public TransformResponse transform(String text) {
        TransformResponse response = client.post().uri(TRANSFORM_PATH)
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

package com.winwin.auth.client;

import com.winwin.auth.dto.TextRequest;
import com.winwin.auth.dto.TransformResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClientException;

@RequiredArgsConstructor
public class DataApiClient {
    private static final String TRANSFORM_PATH = "api/transform";

    private final JsonHttpClient client;

    public TransformResponse transform(String text) {
        var response = client.post(TRANSFORM_PATH, new TextRequest(text), TransformResponse.class);
        if (response.getStatusCode() != HttpStatus.OK) {
            throw new RestClientException("Data service rejected transformation");
        }
        TransformResponse body = response.getBody();
        if (body == null || body.getResult() == null) {
            throw new RestClientException("Missing transformation result");
        }
        return body;
    }
}

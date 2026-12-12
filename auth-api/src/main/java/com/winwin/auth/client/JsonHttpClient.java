package com.winwin.auth.client;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;

public class JsonHttpClient {
    private final RestClient client;

    public JsonHttpClient(RestClient.Builder builder) {
        // Use JSON encoding for scalar values (including strings) as well as DTOs.
        this.client = builder.clone().messageConverters(converters ->
                converters.removeIf(converter -> !(converter instanceof MappingJackson2HttpMessageConverter)))
                .build();
    }

    public <T> ResponseEntity<T> get(String url, Class<T> responseType) {
        return exchange(HttpMethod.GET, url, null, responseType);
    }

    public <T> ResponseEntity<T> post(String url, Object body, Class<T> responseType) {
        return exchange(HttpMethod.POST, url, body, responseType);
    }

    public <T> ResponseEntity<T> put(String url, Object body, Class<T> responseType) {
        return exchange(HttpMethod.PUT, url, body, responseType);
    }

    public <T> ResponseEntity<T> delete(String url, Class<T> responseType) {
        return exchange(HttpMethod.DELETE, url, null, responseType);
    }

    private <T> ResponseEntity<T> exchange(HttpMethod method, String url, Object body, Class<T> responseType) {
        var request = client.method(method).uri(URI.create(url)).accept(MediaType.APPLICATION_JSON);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return request.retrieve()
                .onStatus(status -> !status.is2xxSuccessful(), (sent, received) -> {
                    throw new RestClientException("Upstream returned HTTP " + received.getStatusCode().value());
                })
                .toEntity(responseType);
    }
}

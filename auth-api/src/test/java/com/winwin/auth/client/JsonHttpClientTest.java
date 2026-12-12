package com.winwin.auth.client;

import com.winwin.auth.dto.TextRequest;
import com.winwin.auth.dto.TransformResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class JsonHttpClientTest {
    private static final String BASE_URL = "http://data-api.test";
    private static final String ITEMS = "/items";
    private static final String ITEM = ITEMS + "/7";
    private static final String JSON_RESULT = "{\"result\":\"done\"}";
    private static final String JSON_BODY = "{\"text\":\"hello\"}";

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final JsonHttpClient client = new JsonHttpClient(builder);

    @Test
    void getAcceptsAnAbsoluteUrlWithAQueryAndReadsTheTypedResponse() {
        String url = BASE_URL + ITEMS + "?page=2&search=a%2Fb%20c";
        server.expect(requestTo(url)).andExpect(method(HttpMethod.GET)).andExpect(content().string(""))
                .andRespond(withSuccess(JSON_RESULT, APPLICATION_JSON));

        assertThat(client.get(url, TransformResponse.class).getBody().getResult()).isEqualTo("done");
        server.verify();
    }

    @Test
    void postSendsJsonAndReturnsTheCreatedStatusAndBody() {
        server.expect(requestTo(BASE_URL + ITEMS)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(APPLICATION_JSON)).andExpect(content().json(JSON_BODY))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(APPLICATION_JSON).body(JSON_RESULT));

        var response = client.post(ITEMS, new TextRequest("hello"), TransformResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().getResult()).isEqualTo("done");
        server.verify();
    }

    @Test
    void treatsAStringBodyAndResponseAsJsonStringValues() {
        server.expect(requestTo(BASE_URL + ITEMS)).andExpect(method(HttpMethod.POST))
                .andExpect(content().string("\"hello\""))
                .andRespond(withSuccess("\"done\"", APPLICATION_JSON));

        assertThat(client.post(ITEMS, "hello", String.class).getBody()).isEqualTo("done");
        server.verify();
    }

    @Test
    void putReplacesTheResourceAtTheSuppliedUrl() {
        server.expect(requestTo(BASE_URL + ITEM)).andExpect(method(HttpMethod.PUT))
                .andExpect(content().contentType(APPLICATION_JSON)).andExpect(content().json(JSON_BODY))
                .andRespond(withSuccess(JSON_RESULT, APPLICATION_JSON));

        assertThat(client.put(ITEM, new TextRequest("hello"), TransformResponse.class).getBody().getResult())
                .isEqualTo("done");
        server.verify();
    }

    @Test
    void deleteAcceptsANoContentResponse() {
        server.expect(requestTo(BASE_URL + ITEM)).andExpect(method(HttpMethod.DELETE))
                .andExpect(content().string("")).andRespond(withStatus(HttpStatus.NO_CONTENT));

        var response = client.delete(ITEM, Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        server.verify();
    }
}

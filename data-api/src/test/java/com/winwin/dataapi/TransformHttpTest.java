package com.winwin.dataapi;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "server.address=127.0.0.1")
class TransformHttpTest {
    private static final String TRANSFORM_PATH = "/api/transform";
    private static final String INTERNAL_TOKEN_HEADER = "X-Internal-Token";
    private static final String TOKEN = UUID.randomUUID().toString();
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort
    int port;

    @DynamicPropertySource
    static void configureToken(DynamicPropertyRegistry properties) {
        properties.add("INTERNAL_TOKEN", () -> TOKEN);
    }

    @ParameterizedTest
    @CsvSource({"hello, HELLO", "Привіт Straße i 🌍, ПРИВІТ STRASSE I 🌍", "'', ''"})
    void returnsOnlyTheUppercaseResult(String text, String expected) throws Exception {
        var response = post(JSON.createObjectNode().put("text", text).toString(), TOKEN);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/json");
        assertThat(JSON.readTree(response.body())).isEqualTo(JSON.createObjectNode().put("result", expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "{", "null", "[]", "{}", "{\"text\":null}", "{\"text\":123}",
            "{\"text\":false}", "{\"text\":1.5}", "{\"text\":[]}", "{\"text\":{}}", "{\"text\":\"ok\"} {}"
    })
    void rejectsInvalidJsonOrNonStringText(String body) throws Exception {
        var response = post(body, TOKEN);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"text\":\"hello\"}", "{"})
    void rejectsMissingWrongAndDuplicateHeadersBeforeParsingJson(String body) throws Exception {
        String wrong = UUID.randomUUID().toString();
        assertThat(post(body).statusCode()).isEqualTo(403);
        assertThat(post(body, wrong).statusCode()).isEqualTo(403);
        assertThat(post(body, TOKEN, TOKEN).statusCode()).isEqualTo(403);
        assertThat(post(body, TOKEN, wrong).statusCode()).isEqualTo(403);
        assertThat(post(body, wrong, TOKEN).statusCode()).isEqualTo(403);
    }

    private HttpResponse<String> post(String body, String... tokens) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + TRANSFORM_PATH))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        for (String token : tokens) {
            request.header(INTERNAL_TOKEN_HEADER, token);
        }
        return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}

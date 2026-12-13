package com.winwin.auth.config;

import com.winwin.auth.client.JsonHttpClient;
import com.winwin.auth.client.DataApiClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ConfigurationTest {
    @Test
    void requiresAtLeast32RawUtf8BytesForSigning() {
        var config = new SecurityConfig();
        var env = new MockEnvironment();
        assertThatIllegalStateException().isThrownBy(() -> config.signingKey(env));
        String prefix = UUID.randomUUID().toString().substring(0, 30);
        env.setProperty("JWT_SECRET", prefix + "x");
        assertThatIllegalStateException().isThrownBy(() -> config.signingKey(env));
        env.setProperty("JWT_SECRET", prefix + "ї");
        assertThat(config.signingKey(env).getEncoded().length).isEqualTo(32);
    }

    @Test
    void requiresNonblankInternalTokenBeforeBuildingClient() {
        var env = new MockEnvironment();
        assertThatIllegalStateException().isThrownBy(() -> client(env));
        env.setProperty("INTERNAL_TOKEN", "  ");
        assertThatIllegalStateException().isThrownBy(() -> client(env));
    }

    private JsonHttpClient client(MockEnvironment env) {
        return new DataApiClientConfig().dataApiHttpClient(RestClient.builder(), env, "http://127.0.0.1",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
    }

    @Test
    void restrictsAbsoluteUrlsToTheConfiguredDataApi() {
        var env = new MockEnvironment().withProperty("INTERNAL_TOKEN", UUID.randomUUID().toString());
        JsonHttpClient client = client(env);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> client.get("http://127.0.0.1:1/other", Void.class));
    }

    @ParameterizedTest
    @CsvSource({
            "https://data-api.test, https://data-api.test:443/items",
            "https://data-api.test:443, https://data-api.test/items",
            "http://data-api.test, http://data-api.test:80/items",
            "http://data-api.test:80, http://data-api.test/items"
    })
    void allowsEquivalentDefaultPorts(String baseUrl, URI target) {
        var token = UUID.randomUUID().toString();
        var env = new MockEnvironment().withProperty("INTERNAL_TOKEN", token);
        var builder = RestClient.builder();
        new DataApiClientConfig().dataApiHttpClient(builder, env, baseUrl,
                Duration.ofSeconds(1), Duration.ofSeconds(1));

        var request = new MockClientHttpRequest(HttpMethod.GET, target);
        builder.requestInitializers(initializers -> initializers.forEach(initializer -> initializer.initialize(request)));

        assertThat(token.equals(request.getHeaders().getFirst("X-Internal-Token"))).isTrue();
    }

    @Test
    void retainsTheConfiguredBasePathAndReturnsRedirectsAsErrors() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var reachedRedirectTarget = new AtomicBoolean();
        var token = UUID.randomUUID().toString();
        server.createContext("/internal/api/transform", exchange -> {
            try (exchange) {
                if (!token.equals(exchange.getRequestHeaders().getFirst("X-Internal-Token"))) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                byte[] body = "{\"result\":\"DONE\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.createContext("/redirect", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().add("Location", "/destination");
                exchange.sendResponseHeaders(302, -1);
            }
        });
        server.createContext("/destination", exchange -> {
            try (exchange) {
                reachedRedirectTarget.set(true);
                exchange.sendResponseHeaders(204, -1);
            }
        });
        server.start();
        try {
            String origin = "http://127.0.0.1:" + server.getAddress().getPort();
            var env = new MockEnvironment().withProperty("INTERNAL_TOKEN", token);
            var http = new DataApiClientConfig().dataApiHttpClient(RestClient.builder(), env, origin + "/internal",
                    Duration.ofSeconds(2), Duration.ofSeconds(2));
            assertThat(new DataApiClient(http).transform("hello").getResult()).isEqualTo("DONE");
            assertThatThrownBy(() -> http.get(origin + "/redirect", Void.class))
                    .isInstanceOf(RestClientException.class).hasMessageContaining("302");
            assertThat(reachedRedirectTarget).isFalse();
        } finally {
            server.stop(0);
        }
    }
}

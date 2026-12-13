package com.winwin.auth.config;

import com.winwin.auth.client.DataApiClient;
import com.winwin.auth.client.JsonHttpClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;

class ConfigurationTest {
    @Test
    void configuringDataApiLeavesOtherClientsWithoutItsToken() {
        var builder = RestClient.builder();
        var env = new MockEnvironment().withProperty("INTERNAL_TOKEN", UUID.randomUUID().toString());
        String baseUrl = "https://data-api.test";
        new DataApiClientConfig().dataApiClient(builder, env, baseUrl, Duration.ofSeconds(1), Duration.ofSeconds(1));
        var server = MockRestServiceServer.bindTo(builder).build();
        String otherUrl = baseUrl + "/other";
        server.expect(requestTo(otherUrl))
                .andExpect(request -> assertThat(request.getHeaders().containsKey("X-Internal-Token")).isFalse())
                .andRespond(withNoContent());

        new JsonHttpClient(builder).get(otherUrl, Void.class);
        server.verify();
    }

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

    private DataApiClient client(MockEnvironment env) {
        return new DataApiClientConfig().dataApiClient(RestClient.builder(), env, "http://127.0.0.1",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
    }

    @Test
    void retainsTheConfiguredBasePathAndReturnsRedirectsAsErrors() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var reachedRedirectTarget = new AtomicBoolean();
        var token = UUID.randomUUID().toString();
        String transformPath = "/internal/api/transform";
        server.createContext(transformPath, exchange -> {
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
            var client = new DataApiClientConfig().dataApiClient(RestClient.builder(), env, origin + "/internal",
                    Duration.ofSeconds(2), Duration.ofSeconds(2));
            assertThat(client.transform("hello").getResult()).isEqualTo("DONE");
            server.removeContext(transformPath);
            server.createContext(transformPath, exchange -> {
                try (exchange) {
                    exchange.getResponseHeaders().add("Location", "/destination");
                    exchange.sendResponseHeaders(307, -1);
                }
            });
            assertThatThrownBy(() -> client.transform("hello"))
                    .isInstanceOf(RestClientException.class).hasMessageContaining("307");
            assertThat(reachedRedirectTarget).isFalse();
        } finally {
            server.stop(0);
        }
    }
}

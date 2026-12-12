package com.winwin.auth.config;

import com.winwin.auth.client.DataApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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

    private DataApiClient client(MockEnvironment env) {
        return new DataApiClient(RestClient.builder(), env, "http://127.0.0.1",
                Duration.ofSeconds(1), Duration.ofSeconds(1));
    }
}

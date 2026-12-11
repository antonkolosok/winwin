package com.winwin.dataapi;

import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

class StartupTest {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  \t")
    void refusesMissingOrBlankConfiguration(String value) {
        var runner = new ApplicationContextRunner()
                .withUserConfiguration(DataApiApplication.class)
                .withInitializer(context -> {
                    var sources = context.getEnvironment().getPropertySources();
                    sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
                    String name = StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME;
                    sources.replace(name, new SystemEnvironmentPropertySource(name,
                            value == null ? Map.of() : Map.of("INTERNAL_TOKEN", value)));
                });
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalStateException.class)
                    .rootCause().hasMessageContaining("INTERNAL_TOKEN");
        });
    }
}

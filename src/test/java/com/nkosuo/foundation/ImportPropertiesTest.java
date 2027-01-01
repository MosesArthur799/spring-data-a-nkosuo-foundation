package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;

import com.nkosuo.foundation.config.ImportProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class ImportPropertiesTest {

    private static final String TOO_LONG =
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
            + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";

    private final ApplicationContextRunner app =
            new ApplicationContextRunner().withUserConfiguration(TestConfig.class);

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", TOO_LONG})
    void appDoesNotStartWithoutAUsableName(String name) {
        app.withPropertyValues("imports.run-by=" + name)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void appStartsWithAName() {
        app.withPropertyValues("imports.run-by=Ama Mensah")
                .run(context -> assertThat(context.getBean(ImportProperties.class).runBy())
                        .isEqualTo("Ama Mensah"));
    }

    @Configuration
    @EnableConfigurationProperties(ImportProperties.class)
    static class TestConfig {
    }
}

package com.example.taper.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the scraper's JSON dependency: Spring Boot 4 auto-configures Jackson 3's
 * {@code tools.jackson.databind.json.JsonMapper} and no Jackson 2 {@code ObjectMapper} bean,
 * so asking for the latter would only fail at startup.
 */
class JobScraperServiceWiringTest {

    @Test
    void theScraperCanBeConstructedFromAutoConfiguredJacksonBeans() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class))
                .withUserConfiguration(JobScraperService.class)
                .run(context -> assertThat(context).hasNotFailed()
                        .hasSingleBean(JobScraperService.class));
    }
}

package com.example.taper.service;

import com.example.taper.config.CandidateProfileProperties;
import com.example.taper.config.MatchingProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.autoconfigure.RestClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The full application context needs a database, so this pins the LLM half of the wiring on
 * its own: real Spring AI auto-configuration, no network traffic (no call is made).
 */
class JobMatchServiceWiringTest {

    @Test
    void theMatcherIsBuiltFromAutoConfiguredSpringAiBeans() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(RestClientAutoConfiguration.class,
                        ToolCallingAutoConfiguration.class, OpenAiChatAutoConfiguration.class,
                        ChatClientAutoConfiguration.class))
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues(
                        "spring.ai.openai.api-key=test-key",
                        "taper.matching.max-job-text-chars=12000",
                        "taper.candidate.headline=Senior Java backend engineer",
                        "taper.candidate.skills=Java,Spring Boot",
                        "taper.candidate.resume=classpath:profile/experience.md")
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(JobMatchService.class);
                    assertThat(context.getBean(MatchingProperties.class).maxJobTextChars()).isEqualTo(12_000);
                    assertThat(context.getBean(CandidateProfileProperties.class).asPromptText())
                            .contains("Senior Java backend engineer", "Java, Spring Boot");
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({ CandidateProfileProperties.class, MatchingProperties.class })
    @Import(JobMatchService.class)
    static class TestConfig {

    }
}

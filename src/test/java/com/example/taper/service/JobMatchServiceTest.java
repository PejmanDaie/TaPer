package com.example.taper.service;

import com.example.taper.config.CandidateProfileProperties;
import com.example.taper.config.MatchingProperties;
import com.example.taper.model.MatchCategory;
import com.example.taper.model.record.JobMatchReport;
import com.example.taper.model.record.JobPosting;
import com.example.taper.model.record.MatchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.ByteArrayResource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Exercises the real ChatClient plumbing against a stubbed {@link ChatModel} — no network. */
class JobMatchServiceTest {

    private static final String MODEL_JSON = """
            {
              "jobTitle": "Senior Java Engineer",
              "company": "Acme A/S",
              "location": "Copenhagen, DK",
              "employmentType": "FULL_TIME",
              "seniority": "Senior",
              "remotePolicy": "Hybrid",
              "yearsExperienceRequired": 5,
              "requiredSkills": ["Java", "Spring Boot", "Kafka"],
              "niceToHaveSkills": ["Kubernetes"],
              "matchedSkills": ["Java", "Spring Boot"],
              "missingSkills": ["Kafka"],
              "matchScore": 78,
              "summary": "Backend role on a payments platform.",
              "reasoning": "Strong Java and Spring overlap; no Kafka in production."
            }
            """;

    private ChatModel chatModel;
    private JobMatchService service;

    @BeforeEach
    void setUp() {
        chatModel = mock(ChatModel.class);
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        service = new JobMatchService(ChatClient.builder(chatModel), profile(), properties());
    }

    @Test
    void parsesTheModelsJsonIntoAMatchResultAndStampsTheSourceUrl() {
        stubModelResponse(MODEL_JSON);

        MatchResult result = service.match(posting("https://boards.example.com/acme/jobs/42"));

        assertThat(result.jobTitle()).isEqualTo("Senior Java Engineer");
        assertThat(result.company()).isEqualTo("Acme A/S");
        assertThat(result.yearsExperienceRequired()).isEqualTo(5);
        assertThat(result.matchedSkills()).containsExactly("Java", "Spring Boot");
        assertThat(result.missingSkills()).containsExactly("Kafka");
        assertThat(result.matchScore()).isEqualTo(78);
        assertThat(result.category()).isEqualTo(MatchCategory.STRONG);
        assertThat(result.sourceUrl()).isEqualTo("https://boards.example.com/acme/jobs/42");
    }

    @Test
    void sendsTheProfileAsSystemPromptAndTheRawJobTextAsUserPrompt() {
        stubModelResponse(MODEL_JSON);

        service.match(posting("https://boards.example.com/acme/jobs/42"));

        Prompt prompt = capturePrompt();
        String system = prompt.getInstructions().stream()
                .filter(message -> message.getMessageType() == MessageType.SYSTEM)
                .map(message -> message.getText())
                .findFirst().orElseThrow();
        String user = prompt.getInstructions().stream()
                .filter(message -> message.getMessageType() == MessageType.USER)
                .map(message -> message.getText())
                .findFirst().orElseThrow();

        assertThat(system).contains("Senior Java backend engineer", "Java, Spring Boot",
                "85-100 (EXCELLENT)", "0-29 (MISMATCH)");
        assertThat(user).contains("https://boards.example.com/acme/jobs/42")
                .contains("We need a Java engineer");
    }

    @Test
    void leavesBracesInScrapedTextAlone() {
        stubModelResponse(MODEL_JSON);
        JobPosting withBraces = new JobPosting("Dev", "Acme", "Copenhagen",
                "Write code like Map<String, Object> m = new HashMap<>() {{ put(\"k\", 1); }} daily.",
                "https://example.com/1");

        service.match(withBraces);

        assertThat(capturePrompt().getInstructions().getLast().getText()).contains("{{ put(\"k\", 1); }}");
    }

    @Test
    void truncatesOverlongJobText() {
        stubModelResponse(MODEL_JSON);
        JobMatchService tightBudget = new JobMatchService(ChatClient.builder(chatModel), profile(),
                new MatchingProperties(500, false, false,5));

        tightBudget.match(new JobPosting("Dev", "Acme", "Copenhagen", "x".repeat(5_000), "https://example.com/1"));

        // The user message is job text + the schema instructions Spring AI appends, so measure
        // only the job-text section.
        String user = capturePrompt().getInstructions().getLast().getText();
        String marker = "--- RAW TEXT ---";
        assertThat(user).contains("[truncated]");
        assertThat(user.substring(user.indexOf(marker) + marker.length(), user.indexOf("[truncated]")).strip())
                .isEqualTo("x".repeat(500));
    }

    @Test
    void schemaValidationAcceptsAConformingResponse() {
        // taper.matching.validate-schema defaults to true in production, so pin that path.
        stubModelResponse(MODEL_JSON);
        JobMatchService validating = new JobMatchService(ChatClient.builder(chatModel), profile(),
                new MatchingProperties(12_000, true, false,5));

        assertThat(validating.match(posting("https://example.com/1")).matchScore()).isEqualTo(78);
    }

    @Test
    void schemaValidationRetriesOnceThenAcceptsTheCorrectedResponse() {
        // Two calls, not four: sourceUrl is @JsonIgnore'd, so the schema does not demand a
        // field the model is never asked for.
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(chatResponse("{\"jobTitle\": \"Senior Java Engineer\", \"matchScore\": \"not a number\"}"))
                .thenReturn(chatResponse(MODEL_JSON));
        JobMatchService validating = new JobMatchService(ChatClient.builder(chatModel), profile(),
                new MatchingProperties(12_000, true, false,5));

        MatchResult result = validating.match(posting("https://example.com/1"));

        assertThat(result.matchScore()).isEqualTo(78);
        org.mockito.Mockito.verify(chatModel, org.mockito.Mockito.times(2)).call(any(Prompt.class));
    }

    @Test
    void failsLoudlyWhenTheModelReturnsNothingUsable() {
        stubModelResponse("not json at all");

        assertThatThrownBy(() -> service.match(posting("https://example.com/1")))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void matchAllSkipsPostingsThatFailInsteadOfSinkingTheBatch() {
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(chatResponse("garbage"))
                .thenReturn(chatResponse(MODEL_JSON));

        JobMatchReport report = service.report(List.of(
                posting("https://example.com/broken"), posting("https://example.com/good")));

        assertThat(report.total()).isEqualTo(1);
        assertThat(report.shortlist()).extracting(MatchResult::sourceUrl)
                .containsExactly("https://example.com/good");
    }

    private void stubModelResponse(String content) {
        when(chatModel.call(any(Prompt.class))).thenReturn(chatResponse(content));
    }

    private static ChatResponse chatResponse(String content) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(content))));
    }

    private Prompt capturePrompt() {
        ArgumentCaptor<Prompt> captor = ArgumentCaptor.forClass(Prompt.class);
        org.mockito.Mockito.verify(chatModel, org.mockito.Mockito.atLeastOnce()).call(captor.capture());
        return captor.getValue();
    }

    private static JobPosting posting(String url) {
        return new JobPosting("Senior Java Engineer", "Acme A/S", "Copenhagen",
                "We need a Java engineer with Spring Boot and Kafka experience.", url);
    }

    private static MatchingProperties properties() {
        return new MatchingProperties(12_000, false, false,5);
    }

    private static CandidateProfileProperties profile() {
        CandidateProfileProperties profile = new CandidateProfileProperties();
        profile.setHeadline("Senior Java backend engineer");
        profile.setYearsOfExperience(8);
        profile.setSkills(List.of("Java", "Spring Boot", "PostgreSQL"));
        profile.setResume(new ByteArrayResource("## Roles\n- Backend engineer at Initech.".getBytes()));
        return profile;
    }
}

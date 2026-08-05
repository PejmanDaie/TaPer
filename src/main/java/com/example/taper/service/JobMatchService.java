package com.example.taper.service;

import com.example.taper.config.CandidateProfileProperties;
import com.example.taper.config.MatchingProperties;
import com.example.taper.model.MatchCategory;
import com.example.taper.model.record.JobMatchReport;
import com.example.taper.model.record.JobPosting;
import com.example.taper.model.record.MatchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Turns raw scraped job text into a scored {@link MatchResult} with one LLM call: the model
 * extracts the job's facts and grades them against the candidate profile in the same pass,
 * which keeps the reasoning anchored to the text it just read.
 */
@Service
public class JobMatchService {

    private static final Logger log = LoggerFactory.getLogger(JobMatchService.class);

    private static final String SYSTEM_PROMPT = """
            You are a hard-nosed technical recruiter. You read one raw job posting — scraped web
            text, so expect navigation, cookie banners and footer noise — and you do two things:

            1. EXTRACT the job's facts. Only what the text actually states. If the text does not
               say, use null for a single value or an empty list for a list. Never invent a
               company, location, salary or requirement, and never carry a detail over from the
               candidate profile into the extracted job fields.
            2. SCORE the fit against the candidate profile below, 0-100.

            Scoring rules:
            - Judge against the must-have requirements first; nice-to-haves move the score by a
              few points at most.
            - A skill counts as matched only if the profile evidences it. Adjacent experience
              (Kotlin for a Java role, Postgres for a "SQL" requirement) counts as partial —
              list it in matchedSkills but keep the score honest.
            - Seniority mismatches are expensive in both directions: a staff-level posting for a
              mid-level profile, and a junior posting for a senior profile, both score low.
            - Any deal breaker listed in the profile, or a hard requirement the candidate cannot
              meet (work permit, licence, mandatory on-site in the wrong country, required
              language), caps the score below 30 regardless of technical overlap.
            - A posting that is not a job description at all (search page, expired listing, login
              wall) scores 0 and says so in the summary.

            Score bands — use these boundaries exactly:
            %s
            Fields: matchedSkills are profile skills the posting asks for; missingSkills are
            must-haves with no support in the profile. summary is one sentence on the role itself.
            reasoning is 2-3 sentences justifying the score, naming the decisive requirements.

            %s
            """;

    private final ChatClient chatClient;
    private final MatchingProperties properties;

    public JobMatchService(ChatClient.Builder chatClientBuilder,
                           CandidateProfileProperties candidateProfile,
                           MatchingProperties properties) {
        this.properties = properties;
        // No template params anywhere in this client: raw job text routinely contains { and },
        // which the StringTemplate renderer would try to interpret.
        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT.formatted(MatchCategory.rubric(), candidateProfile.asPromptText()))
                .build();
    }

    /**
     * Parses and scores a single posting.
     *
     * @throws IllegalStateException if the model returns nothing usable
     */
    public MatchResult match(JobPosting posting) {
        MatchResult result = chatClient.prompt()
                .user(renderJob(posting))
                .call()
                .entity(MatchResult.class, entityOptions());

        if (result == null) {
            throw new IllegalStateException("Model returned no MatchResult for " + posting.sourceUrl());
        }
        MatchResult withSource = result.withSourceUrl(posting.sourceUrl());
        log.debug("Matched '{}' at {}: {} ({})", withSource.jobTitle(), withSource.company(),
                withSource.matchScore(), withSource.category());
        return withSource;
    }

    /**
     * Scores every posting, skipping the ones the model or the API chokes on so a single bad
     * page cannot sink the whole batch.
     */
    public List<MatchResult> matchAll(List<JobPosting> postings) {
        List<MatchResult> results = new ArrayList<>(postings.size());
        for (JobPosting posting : postings) {
            try {
                results.add(match(posting));
            }
            catch (RuntimeException ex) {
                log.warn("Skipping {} — matching failed: {}", posting.sourceUrl(), ex.getMessage());
            }
        }
        return results;
    }

    /** Scores everything and groups the results by {@link MatchCategory}. */
    public JobMatchReport report(List<JobPosting> postings) {
        return JobMatchReport.from(matchAll(postings));
    }

    private Consumer<ChatClient.EntityParamSpec> entityOptions() {
        return spec -> {
            if (properties.validateSchema()) {
                spec.validateSchema();
            }
            if (properties.useProviderStructuredOutput()) {
                spec.useProviderStructuredOutput();
            }
        };
    }

    private String renderJob(JobPosting posting) {
        StringBuilder prompt = new StringBuilder("Job posting scraped from: ")
                .append(posting.sourceUrl()).append('\n');
        if (StringUtils.hasText(posting.title())) {
            prompt.append("Page title: ").append(posting.title()).append('\n');
        }
        if (StringUtils.hasText(posting.company())) {
            prompt.append("Company hint (may be wrong): ").append(posting.company()).append('\n');
        }
        if (StringUtils.hasText(posting.location())) {
            prompt.append("Location hint (may be wrong): ").append(posting.location()).append('\n');
        }
        return prompt.append("\n--- RAW TEXT ---\n")
                .append(truncate(posting.rawDescription()))
                .toString();
    }

    private String truncate(String rawText) {
        if (rawText == null) {
            return "";
        }
        int limit = properties.maxJobTextChars();
        if (rawText.length() <= limit) {
            return rawText;
        }
        log.debug("Truncating job text from {} to {} characters", rawText.length(), limit);
        return rawText.substring(0, limit) + "\n[truncated]";
    }
}

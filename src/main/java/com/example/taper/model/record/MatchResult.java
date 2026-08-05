package com.example.taper.model.record;

import com.example.taper.model.MatchCategory;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.List;

/**
 * What the LLM produces for one job posting: the facts it extracted from the raw scraped
 * text, plus how well those facts line up with the candidate profile.
 * <p>
 * Every field except {@code sourceUrl} is filled by the model — {@code sourceUrl} is set
 * from the scrape via {@link #withSourceUrl(String)} so it can never be hallucinated.
 */
public record MatchResult(
        String jobTitle,
        String company,
        String location,
        String employmentType,
        String seniority,
        String remotePolicy,
        Integer yearsExperienceRequired,
        List<String> requiredSkills,
        List<String> niceToHaveSkills,
        List<String> matchedSkills,
        List<String> missingSkills,
        int matchScore,
        String summary,
        String reasoning,
        // Kept out of the generated JSON schema: the model must not be asked for it (every
        // schema property is "required", so an unrequestable field would fail validation and
        // burn a full round of retries on every single call).
        @JsonIgnore String sourceUrl
) {

    public MatchResult {
        matchScore = Math.clamp(matchScore, 0, 100);
        requiredSkills = copyOrEmpty(requiredSkills);
        niceToHaveSkills = copyOrEmpty(niceToHaveSkills);
        matchedSkills = copyOrEmpty(matchedSkills);
        missingSkills = copyOrEmpty(missingSkills);
    }

    /** Derived, never model-supplied: the bucket this score falls into. */
    public MatchCategory category() {
        return MatchCategory.fromScore(matchScore);
    }

    public MatchResult withSourceUrl(String url) {
        return new MatchResult(jobTitle, company, location, employmentType, seniority, remotePolicy,
                yearsExperienceRequired, requiredSkills, niceToHaveSkills, matchedSkills, missingSkills,
                matchScore, summary, reasoning, url);
    }

    private static List<String> copyOrEmpty(List<String> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}

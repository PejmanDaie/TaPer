package com.example.taper.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The candidate's own experience — everything a job is matched against.
 * <p>
 * The bulk of it lives in a free-text resource ({@code taper.candidate.resume}, by default
 * {@code classpath:profile/experience.md}) so it can be edited without touching code; the
 * structured fields below are hard filters and hints that keep the model honest.
 */
@ConfigurationProperties(prefix = "taper.candidate")
public class CandidateProfileProperties {

    private static final Logger log = LoggerFactory.getLogger(CandidateProfileProperties.class);

    /** Free-text CV / experience description. Markdown or plain text, both fine. */
    private Resource resume;

    /** One-line positioning, e.g. "Senior Java backend engineer". */
    private String headline = "";

    /** Total years of professional experience. */
    private Integer yearsOfExperience;

    /** Core technologies the candidate can claim without hedging. */
    private List<String> skills = new ArrayList<>();

    /** Technologies with some exposure but not depth — scored as partial matches. */
    private List<String> familiarSkills = new ArrayList<>();

    /** Acceptable locations / work models, e.g. "Copenhagen", "Remote (EU)". */
    private List<String> preferredLocations = new ArrayList<>();

    /** Spoken languages, e.g. "English (fluent)", "Danish (basic)". */
    private List<String> languages = new ArrayList<>();

    /** Hard "no" conditions. Any of these present in a posting caps the score in MISMATCH. */
    private List<String> dealBreakers = new ArrayList<>();

    private volatile String cachedPromptText;

    /**
     * Renders the profile as the prompt block the matcher sends as its system message.
     * Read once and cached; restart the app after editing the resume resource.
     */
    public String asPromptText() {
        String text = cachedPromptText;
        if (text == null) {
            synchronized (this) {
                text = cachedPromptText;
                if (text == null) {
                    text = render();
                    cachedPromptText = text;
                }
            }
        }
        return text;
    }

    private String render() {
        StringBuilder profile = new StringBuilder("# Candidate profile\n");
        appendLine(profile, "Headline", headline);
        if (yearsOfExperience != null) {
            appendLine(profile, "Years of professional experience", String.valueOf(yearsOfExperience));
        }
        appendList(profile, "Strong skills", skills);
        appendList(profile, "Familiar with (partial credit only)", familiarSkills);
        appendList(profile, "Acceptable locations / work models", preferredLocations);
        appendList(profile, "Languages", languages);
        appendList(profile, "Deal breakers (force MISMATCH)", dealBreakers);

        String resumeText = readResume();
        if (StringUtils.hasText(resumeText)) {
            profile.append("\n# Experience in detail\n").append(resumeText).append('\n');
        }

        if (!StringUtils.hasText(resumeText) && skills.isEmpty() && !StringUtils.hasText(headline)) {
            log.warn("No candidate profile configured: set 'taper.candidate.*' or fill in {}. "
                    + "Match scores will be meaningless until you do.", resume);
        }
        return profile.toString();
    }

    private String readResume() {
        if (resume == null) {
            return "";
        }
        if (!resume.exists()) {
            log.warn("Candidate resume resource {} does not exist; matching on the structured profile only.", resume);
            return "";
        }
        try {
            return resume.getContentAsString(StandardCharsets.UTF_8).strip();
        }
        catch (IOException ex) {
            throw new UncheckedIOException("Unable to read candidate resume from " + resume, ex);
        }
    }

    private static void appendLine(StringBuilder target, String label, String value) {
        if (StringUtils.hasText(value)) {
            target.append("- ").append(label).append(": ").append(value.strip()).append('\n');
        }
    }

    private static void appendList(StringBuilder target, String label, List<String> values) {
        if (values != null && !values.isEmpty()) {
            target.append("- ").append(label).append(": ").append(String.join(", ", values)).append('\n');
        }
    }

    // --- getters / setters (required for relaxed binding) ---

    public Resource getResume() {
        return resume;
    }

    public void setResume(Resource resume) {
        this.resume = resume;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public Integer getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Integer yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getFamiliarSkills() {
        return familiarSkills;
    }

    public void setFamiliarSkills(List<String> familiarSkills) {
        this.familiarSkills = familiarSkills;
    }

    public List<String> getPreferredLocations() {
        return preferredLocations;
    }

    public void setPreferredLocations(List<String> preferredLocations) {
        this.preferredLocations = preferredLocations;
    }

    public List<String> getLanguages() {
        return languages;
    }

    public void setLanguages(List<String> languages) {
        this.languages = languages;
    }

    public List<String> getDealBreakers() {
        return dealBreakers;
    }

    public void setDealBreakers(List<String> dealBreakers) {
        this.dealBreakers = dealBreakers;
    }
}

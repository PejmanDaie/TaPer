package com.example.taper.model;

/**
 * Buckets a {@code matchScore} (0-100) into an actionable category.
 * <p>
 * Declared from best to worst; {@link #rubric()} renders the same thresholds into the LLM
 * prompt so the model scores against exactly the boundaries used to categorise afterwards.
 */
public enum MatchCategory {

    EXCELLENT(85, "Apply immediately",
            "Meets the seniority bar and nearly every must-have; any gap is trivial to pick up on the job."),
    STRONG(70, "Worth applying",
            "Meets most must-haves; one or two gaps that adjacent experience credibly covers."),
    MODERATE(50, "Apply if the role appeals",
            "About half of the must-haves are covered, or the seniority/domain is a stretch."),
    WEAK(30, "Long shot",
            "Only peripheral overlap: a few shared technologies, but the core requirements are unmet."),
    MISMATCH(0, "Skip",
            "Different discipline or seniority, or a hard requirement (licence, language, on-site) that cannot be met.");

    private final int minScore;
    private final String advice;
    private final String description;

    MatchCategory(int minScore, String advice, String description) {
        this.minScore = minScore;
        this.advice = advice;
        this.description = description;
    }

    public int minScore() {
        return minScore;
    }

    public String advice() {
        return advice;
    }

    public String description() {
        return description;
    }

    public static MatchCategory fromScore(int score) {
        int clamped = Math.clamp(score, 0, 100);
        for (MatchCategory category : values()) {
            if (clamped >= category.minScore) {
                return category;
            }
        }
        return MISMATCH;
    }

    /** Scoring guide handed to the model, derived from the thresholds above. */
    public static String rubric() {
        StringBuilder rubric = new StringBuilder();
        int upperBound = 100;
        for (MatchCategory category : values()) {
            rubric.append("- %d-%d (%s): %s%n".formatted(category.minScore, upperBound, category, category.description));
            upperBound = category.minScore - 1;
        }
        return rubric.toString();
    }
}

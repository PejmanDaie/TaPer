package com.example.taper.model.record;

import com.example.taper.model.MatchCategory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MatchResultTest {

    @Test
    void normalisesTheModelsNullListsAndOutOfRangeScores() {
        MatchResult result = result(140, null);

        assertThat(result.matchScore()).isEqualTo(100);
        assertThat(result.requiredSkills()).isEmpty();
        assertThat(result.matchedSkills()).isEmpty();
        assertThat(result.category()).isEqualTo(MatchCategory.EXCELLENT);
    }

    @Test
    void derivesTheCategoryFromTheScore() {
        assertThat(result(72, List.of("Java")).category()).isEqualTo(MatchCategory.STRONG);
        assertThat(result(12, List.of()).category()).isEqualTo(MatchCategory.MISMATCH);
    }

    @Test
    void keepsEverythingButTheUrlWhenStampingTheSource() {
        MatchResult stamped = result(80, List.of("Java")).withSourceUrl("https://example.com/jobs/42");

        assertThat(stamped.sourceUrl()).isEqualTo("https://example.com/jobs/42");
        assertThat(stamped.jobTitle()).isEqualTo("Backend Engineer");
        assertThat(stamped.matchedSkills()).containsExactly("Java");
        assertThat(stamped.matchScore()).isEqualTo(80);
    }

    private static MatchResult result(int score, List<String> skills) {
        return new MatchResult("Backend Engineer", "Acme", "Copenhagen", "FULL_TIME", "Senior",
                "Hybrid", 5, skills, skills, skills, skills, score, "A backend role.", "Because.", null);
    }
}

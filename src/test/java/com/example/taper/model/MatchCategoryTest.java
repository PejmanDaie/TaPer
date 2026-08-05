package com.example.taper.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class MatchCategoryTest {

    @ParameterizedTest
    @CsvSource({
            "100, EXCELLENT", "85, EXCELLENT",
            "84, STRONG", "70, STRONG",
            "69, MODERATE", "50, MODERATE",
            "49, WEAK", "30, WEAK",
            "29, MISMATCH", "0, MISMATCH"
    })
    void bucketsScoresAtTheBoundaries(int score, MatchCategory expected) {
        assertThat(MatchCategory.fromScore(score)).isEqualTo(expected);
    }

    @Test
    void clampsScoresOutsideZeroToHundred() {
        assertThat(MatchCategory.fromScore(150)).isEqualTo(MatchCategory.EXCELLENT);
        assertThat(MatchCategory.fromScore(-20)).isEqualTo(MatchCategory.MISMATCH);
    }

    @Test
    void rubricCoversEveryScoreWithoutGapsOrOverlap() {
        String rubric = MatchCategory.rubric();

        assertThat(rubric).contains("85-100 (EXCELLENT)", "70-84 (STRONG)", "0-29 (MISMATCH)");
        // Every score has exactly one band, so the rubric the model reads matches fromScore().
        for (int score = 0; score <= 100; score++) {
            MatchCategory category = MatchCategory.fromScore(score);
            assertThat(score).isBetween(category.minScore(), upperBoundOf(category));
        }
    }

    private static int upperBoundOf(MatchCategory category) {
        int index = category.ordinal();
        return index == 0 ? 100 : MatchCategory.values()[index - 1].minScore() - 1;
    }
}

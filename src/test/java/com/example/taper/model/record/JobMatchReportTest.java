package com.example.taper.model.record;

import com.example.taper.model.MatchCategory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JobMatchReportTest {

    @Test
    void ranksBestFirstAndGroupsByCategory() {
        JobMatchReport report = JobMatchReport.from(List.of(
                scored("Junior Dev", 20), scored("Staff Engineer", 91),
                scored("Backend Engineer", 74), scored("Fullstack Dev", 55)));

        assertThat(report.total()).isEqualTo(4);
        assertThat(report.ranked()).extracting(MatchResult::jobTitle)
                .containsExactly("Staff Engineer", "Backend Engineer", "Fullstack Dev", "Junior Dev");
        assertThat(report.in(MatchCategory.EXCELLENT)).extracting(MatchResult::jobTitle)
                .containsExactly("Staff Engineer");
        assertThat(report.in(MatchCategory.WEAK)).isEmpty();
        assertThat(report.byCategory()).containsOnlyKeys(MatchCategory.EXCELLENT, MatchCategory.STRONG,
                MatchCategory.MODERATE, MatchCategory.MISMATCH);
    }

    @Test
    void shortlistsOnlyStrongAndBetter() {
        JobMatchReport report = JobMatchReport.from(List.of(
                scored("Staff Engineer", 91), scored("Backend Engineer", 70),
                scored("Fullstack Dev", 69), scored("Junior Dev", 20)));

        assertThat(report.shortlist()).extracting(MatchResult::jobTitle)
                .containsExactly("Staff Engineer", "Backend Engineer");
    }

    @Test
    void handlesAnEmptyBatch() {
        JobMatchReport report = JobMatchReport.from(List.of());

        assertThat(report.total()).isZero();
        assertThat(report.shortlist()).isEmpty();
        assertThat(report.byCategory()).isEmpty();
    }

    private static MatchResult scored(String title, int score) {
        return new MatchResult(title, "Acme", "Copenhagen", "FULL_TIME", "Senior", "Hybrid", 5,
                List.of(), List.of(), List.of(), List.of(), score, "summary", "reasoning",
                "https://example.com/" + score);
    }
}

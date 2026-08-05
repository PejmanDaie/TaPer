package com.example.taper.model.record;

import com.example.taper.model.MatchCategory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A batch of scored jobs, grouped by {@link MatchCategory} and ranked by score.
 */
public record JobMatchReport(
        Map<MatchCategory, List<MatchResult>> byCategory,
        List<MatchResult> ranked
) {

    private static final Comparator<MatchResult> BEST_FIRST =
            Comparator.comparingInt(MatchResult::matchScore).reversed()
                    .thenComparing(MatchResult::jobTitle, Comparator.nullsLast(Comparator.naturalOrder()));

    public static JobMatchReport from(List<MatchResult> results) {
        List<MatchResult> ranked = results.stream().sorted(BEST_FIRST).toList();

        Map<MatchCategory, List<MatchResult>> grouped = new EnumMap<>(MatchCategory.class);
        for (MatchResult result : ranked) {
            grouped.computeIfAbsent(result.category(), category -> new ArrayList<>()).add(result);
        }
        grouped.replaceAll((category, matches) -> List.copyOf(matches));

        return new JobMatchReport(Map.copyOf(grouped), ranked);
    }

    /** The jobs actually worth spending time on. */
    public List<MatchResult> shortlist() {
        return ranked.stream()
                .filter(result -> result.category().minScore() >= MatchCategory.STRONG.minScore())
                .toList();
    }

    public List<MatchResult> in(MatchCategory category) {
        return byCategory.getOrDefault(category, List.of());
    }

    public int total() {
        return ranked.size();
    }
}

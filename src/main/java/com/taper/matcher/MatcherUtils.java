package com.taper.matcher;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Minimal matching utility used by matcher_service and CLI.
 * - tokenize(text): basic normalization + split on non-word
 * - scoreByKeywords(text, keywords): returns score and matched keywords
 * - supports fuzzy matching via Levenshtein distance
 */
public final class MatcherUtils {

    private MatcherUtils() {}

    private static final Pattern NON_WORD = Pattern.compile("[^\\p{L}\\p{Nd}]+");

    public static List<String> tokenize(String text) {
        if (text == null) return Collections.emptyList();
        String norm = Normalizer.normalize(text, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        // remove diacritics
        norm = norm.replaceAll("\\p{M}", "");
        String[] parts = NON_WORD.split(norm);
        return Arrays.stream(parts)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * Score text against a list of keywords.
     * Returns a map: {"score": Double, "matched": List<String>}
     * Score is matched_count / keywords.size().
     * fuzzyThreshold: max Levenshtein distance to accept a fuzzy match (e.g., 1 or 2). Use 0 for exact-only.
     */
    public static MatchResult scoreByKeywords(String text, List<String> keywords, int fuzzyThreshold) {
        List<String> tokens = tokenize(text);
        Set<String> tokenSet = new HashSet<>(tokens);
        List<String> matched = new ArrayList<>();
        for (String kw : keywords) {
            String k = kw == null ? "" : kw.trim().toLowerCase(Locale.ROOT);
            if (k.isEmpty()) continue;
            List<String> kwTokens = tokenize(k);
            boolean hit = false;
            // exact match any token
            for (String kt : kwTokens) {
                if (tokenSet.contains(kt)) {
                    hit = true;
                    break;
                }
            }
            // fuzzy fallback: check levenshtein distance against tokens
            if (!hit && fuzzyThreshold > 0) {
                outer:
                for (String kt : kwTokens) {
                    for (String t : tokenSet) {
                        if (levenshteinDistance(kt, t) <= fuzzyThreshold) {
                            hit = true;
                            break outer;
                        }
                    }
                }
            }
            if (hit) matched.add(kw);
        }
        double score = keywords.isEmpty() ? 0.0 : ((double) matched.size() / (double) keywords.size());
        return new MatchResult(score, matched);
    }

    // Simple Levenshtein implementation
    public static int levenshteinDistance(String a, String b) {
        if (a == null) a = "";
        if (b == null) b = "";
        int la = a.length();
        int lb = b.length();
        if (la == 0) return lb;
        if (lb == 0) return la;
        int[] prev = new int[lb + 1];
        int[] cur = new int[lb + 1];
        for (int j = 0; j <= lb; j++) prev[j] = j;
        for (int i = 1; i <= la; i++) {
            cur[0] = i;
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= lb; j++) {
                int cost = (ca == b.charAt(j - 1)) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev; prev = cur; cur = tmp;
        }
        return prev[lb];
    }

    public static class MatchResult {
        private final double score;
        private final List<String> matchedKeywords;

        public MatchResult(double score, List<String> matchedKeywords) {
            this.score = score;
            this.matchedKeywords = Collections.unmodifiableList(new ArrayList<>(matchedKeywords));
        }

        public double getScore() {
            return score;
        }

        public List<String> getMatchedKeywords() {
            return matchedKeywords;
        }

        @Override
        public String toString() {
            return "MatchResult{score=" + score + ", matched=" + matchedKeywords + "}";
        }
    }
}

package com.taper.matcher;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MatcherUtilsTest {

    @Test
    public void testTokenizeAndScoreExact() {
        String text = "Experienced Java developer with Spring Boot and REST APIs.";
        List<String> keywords = List.of("Java", "Spring Boot", "Kubernetes");
        MatcherUtils.MatchResult res = MatcherUtils.scoreByKeywords(text, keywords, 0);
        assertEquals(2.0/3.0, res.getScore(), 1e-6);
        assertTrue(res.getMatchedKeywords().contains("Java"));
        assertTrue(res.getMatchedKeywords().contains("Spring Boot"));
    }

    @Test
    public void testFuzzyMatch() {
        String text = "Experienced Jva developer with Spring Boot."; // typo Jva
        List<String> keywords = List.of("Java", "Spring Boot");
        MatcherUtils.MatchResult res = MatcherUtils.scoreByKeywords(text, keywords, 1);
        assertEquals(1.0, res.getScore(), 1e-6);
    }
}
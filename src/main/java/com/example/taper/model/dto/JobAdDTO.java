package com.example.taper.model.dto;

import java.time.Instant;
import java.util.List;

public record JobAdDTO(
        Long id,
        String jobUrl,
        String title,
        String company,
        String location,
        String employmentType,
        String seniority,
        String remotePolicy,
        Integer yearsExperienceRequired,
        int matchScore,
        String category,
        String summary,
        String reasoning,
        List<String> matchedSkills,
        List<String> missingSkills,
        Instant scrapedAt,
        Instant scoredAt,
        Long sourceId
) {
}

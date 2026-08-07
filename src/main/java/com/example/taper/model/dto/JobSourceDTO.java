package com.example.taper.model.dto;

import java.time.Instant;

public record JobSourceDTO(
        Long id,
        String name,
        String type,
        boolean enabled,
        String listingUrl,
        String linkSelector,
        String keywords,
        String location,
        int maxJobsPerRun,
        long minDelayMillis,
        boolean respectRobots,
        Instant lastRunAt,
        String notes
) {
}

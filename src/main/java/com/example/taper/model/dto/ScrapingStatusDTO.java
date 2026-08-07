package com.example.taper.model.dto;

public record ScrapingStatusDTO(
        long totalJobsScraped,
        long matchedJobs,
        String status
) {
}

package com.example.taper.model.record;

public record JobPosting(
        String title,
        String company,
        String location,
        String rawDescription,
        String sourceUrl
) {}
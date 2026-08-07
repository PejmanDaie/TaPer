package com.example.taper.model.dto;

import java.time.Instant;

public record ResumeDTO(
        Long id,
        String name,
        String originalFileName,
        Instant uploadedAt,
        Instant tailoredAt,
        String jobDescription,
        boolean isDefault
) {
}

package com.example.taper.model.dto;
import java.time.Instant;
public record TailoredResumeDTO(Long id, Long baseResumeId, String latex, boolean pdfAvailable, String model, Instant createdAt) {}

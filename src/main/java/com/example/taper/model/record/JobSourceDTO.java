package com.example.taper.model.record;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

public class JobSourceDTO {

    public record create(
            @NotBlank(message = "Source name is required")
            String name,

            @URL(message = "Must be a valid URL")
            String url
    ) {}

    // What the API returns back to the client
    public record response(
            Long id,
            String name,
            String url
    ) {}
}

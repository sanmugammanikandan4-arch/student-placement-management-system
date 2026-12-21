package com.placement.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public final class CompanyDtos {

    private CompanyDtos() {}

    public record CompanyRequest(
            @NotBlank(message = "Company name is required.")
            @Size(min = 2, max = 150, message = "Company name must be between 2 and 150 characters.")
            String name,

            @NotBlank(message = "Industry is required.")
            @Size(max = 100, message = "Industry must be at most 100 characters.")
            String industry,

            @Size(max = 255, message = "Website must be at most 255 characters.")
            String website,

            @NotBlank(message = "Location is required.")
            @Size(max = 150, message = "Location must be at most 150 characters.")
            String location,

            @Size(max = 120, message = "HR name must be at most 120 characters.")
            String hrName,

            @Email(message = "Please enter a valid HR email address.")
            @Size(max = 160, message = "HR email must be at most 160 characters.")
            String hrEmail,

            @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Please enter a valid HR phone number.")
            String hrPhone,

            @Size(max = 2000, message = "Description must be at most 2000 characters.")
            String description
    ) {}

    public record CompanyResponse(
            Long id,
            String name,
            String industry,
            String website,
            String location,
            String hrName,
            String hrEmail,
            String hrPhone,
            String description,
            long jobCount,
            LocalDateTime createdAt
    ) {}
}

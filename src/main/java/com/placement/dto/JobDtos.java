package com.placement.dto;

import com.placement.model.ApplicationStatus;
import com.placement.model.JobStatus;
import com.placement.model.JobType;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class JobDtos {

    private JobDtos() {}

    public record JobRequest(
            @NotNull(message = "Company is required.")
            Long companyId,

            @NotBlank(message = "Job title is required.")
            @Size(min = 2, max = 150, message = "Job title must be between 2 and 150 characters.")
            String title,

            @NotNull(message = "Role type is required.")
            JobType roleType,

            @NotBlank(message = "Location is required.")
            @Size(max = 150, message = "Location must be at most 150 characters.")
            String location,

            @NotNull(message = "Package (LPA) is required.")
            @DecimalMin(value = "0.0", message = "Package cannot be negative.")
            @DecimalMax(value = "500.0", message = "Package cannot exceed 500 LPA.")
            Double packageLpa,

            @Size(max = 80, message = "Salary display must be at most 80 characters.")
            String salaryDisplay,

            @NotNull(message = "Minimum CGPA is required.")
            @DecimalMin(value = "0.0", message = "Minimum CGPA must be at least 0.0.")
            @DecimalMax(value = "10.0", message = "Minimum CGPA cannot exceed 10.0.")
            Double minCgpa,

            @NotNull(message = "Maximum active backlogs is required.")
            @Min(value = 0, message = "Maximum active backlogs cannot be negative.")
            @Max(value = 30, message = "Maximum active backlogs cannot exceed 30.")
            Integer maxActiveBacklogs,

            @NotBlank(message = "Eligible departments are required.")
            @Size(max = 500, message = "Eligible departments must be at most 500 characters.")
            String eligibleDepartments,

            @Size(max = 1000, message = "Required skills must be at most 1000 characters.")
            String requiredSkills,

            @NotBlank(message = "Job description is required.")
            @Size(max = 3000, message = "Description must be at most 3000 characters.")
            String description,

            @NotNull(message = "Application deadline is required.")
            LocalDate applicationDeadline,

            @NotNull(message = "Openings count is required.")
            @Min(value = 1, message = "Openings must be at least 1.")
            @Max(value = 1000, message = "Openings cannot exceed 1000.")
            Integer openings,

            JobStatus status
    ) {}

    public record JobStatusUpdateRequest(
            @NotNull(message = "Job status is required.")
            JobStatus status
    ) {}

    public record JobResponse(
            Long id,
            Long companyId,
            String companyName,
            String companyIndustry,
            String title,
            JobType roleType,
            String location,
            Double packageLpa,
            String salaryDisplay,
            Double minCgpa,
            Integer maxActiveBacklogs,
            String eligibleDepartments,
            String requiredSkills,
            String description,
            LocalDate applicationDeadline,
            JobStatus status,
            Integer openings,
            long applicationCount,
            boolean eligible,
            String eligibilityMessage,
            boolean alreadyApplied,
            ApplicationStatus applicationStatus,
            LocalDateTime createdAt
    ) {}
}

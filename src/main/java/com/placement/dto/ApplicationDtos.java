package com.placement.dto;

import com.placement.model.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class ApplicationDtos {

    private ApplicationDtos() {}

    public record ApplyRequest(
            @NotNull(message = "Job ID is required.")
            Long jobId,

            @Size(max = 1500, message = "Cover note must be at most 1500 characters.")
            String coverNote
    ) {}

    public record UpdateApplicationStatusRequest(
            @NotNull(message = "Status is required.")
            ApplicationStatus status,

            @Size(max = 1000, message = "Remarks must be at most 1000 characters.")
            String adminRemarks,

            LocalDateTime interviewDate
    ) {}

    public record ApplicationResponse(
            Long id,
            Long jobId,
            String jobTitle,
            String companyName,
            String jobLocation,
            Double packageLpa,
            String salaryDisplay,
            Long studentProfileId,
            String studentName,
            String studentEmail,
            String rollNumber,
            String department,
            Double cgpa,
            Integer activeBacklogs,
            boolean hasResume,
            String resumeOriginalName,
            ApplicationStatus status,
            String coverNote,
            String adminRemarks,
            LocalDateTime interviewDate,
            LocalDateTime appliedAt,
            LocalDateTime updatedAt
    ) {}
}

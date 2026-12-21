package com.placement.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class StudentDtos {

    private StudentDtos() {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
            String fullName,

            @NotBlank(message = "Roll number is required.")
            @Size(min = 2, max = 40, message = "Roll number must be between 2 and 40 characters.")
            String rollNumber,

            @Pattern(regexp = "^$|^[0-9+\\-\\s()]{7,20}$", message = "Please enter a valid phone number.")
            String phone,

            @NotBlank(message = "Department is required.")
            String department,

            @NotNull(message = "Graduation year is required.")
            @Min(value = 2020, message = "Graduation year must be 2020 or later.")
            @Max(value = 2035, message = "Graduation year must be 2035 or earlier.")
            Integer graduationYear,

            LocalDate dateOfBirth,

            @Size(max = 20, message = "Gender must be at most 20 characters.")
            String gender,

            @Size(max = 300, message = "Address must be at most 300 characters.")
            String address,

            @Size(max = 1000, message = "Skills must be at most 1000 characters.")
            String skills,

            @Size(max = 300, message = "Portfolio URL must be at most 300 characters.")
            String portfolioUrl,

            @Size(max = 300, message = "LinkedIn URL must be at most 300 characters.")
            String linkedinUrl,

            @Size(max = 300, message = "GitHub URL must be at most 300 characters.")
            String githubUrl,

            @Size(max = 1500, message = "Bio must be at most 1500 characters.")
            String bio
    ) {}

    public record UpdateAcademicsRequest(
            @DecimalMin(value = "0.0", message = "10th percentage must be at least 0.")
            @DecimalMax(value = "100.0", message = "10th percentage cannot exceed 100.")
            Double tenthPercentage,

            @Size(max = 100, message = "10th board must be at most 100 characters.")
            String tenthBoard,

            @Min(value = 2005, message = "10th passing year must be 2005 or later.")
            @Max(value = 2035, message = "10th passing year must be 2035 or earlier.")
            Integer tenthPassingYear,

            @DecimalMin(value = "0.0", message = "12th percentage must be at least 0.")
            @DecimalMax(value = "100.0", message = "12th percentage cannot exceed 100.")
            Double twelfthPercentage,

            @Size(max = 100, message = "12th board must be at most 100 characters.")
            String twelfthBoard,

            @Min(value = 2005, message = "12th passing year must be 2005 or later.")
            @Max(value = 2035, message = "12th passing year must be 2035 or earlier.")
            Integer twelfthPassingYear,

            @NotNull(message = "CGPA is required.")
            @DecimalMin(value = "0.0", message = "CGPA must be at least 0.0.")
            @DecimalMax(value = "10.0", message = "CGPA cannot exceed 10.0.")
            Double cgpa,

            @NotNull(message = "Current semester is required.")
            @Min(value = 1, message = "Semester must be between 1 and 10.")
            @Max(value = 10, message = "Semester must be between 1 and 10.")
            Integer currentSemester,

            @NotNull(message = "Active backlogs count is required.")
            @Min(value = 0, message = "Active backlogs cannot be negative.")
            @Max(value = 30, message = "Active backlogs cannot exceed 30.")
            Integer activeBacklogs,

            @Min(value = 0, message = "Total backlogs cannot be negative.")
            @Max(value = 50, message = "Total backlogs cannot exceed 50.")
            Integer totalBacklogs,

            @NotBlank(message = "Degree is required.")
            @Size(max = 80, message = "Degree must be at most 80 characters.")
            String degree,

            @Size(max = 120, message = "Specialization must be at most 120 characters.")
            String specialization
    ) {}

    public record AcademicDetailsDto(
            Double tenthPercentage,
            String tenthBoard,
            Integer tenthPassingYear,
            Double twelfthPercentage,
            String twelfthBoard,
            Integer twelfthPassingYear,
            Double cgpa,
            Integer currentSemester,
            Integer activeBacklogs,
            Integer totalBacklogs,
            String degree,
            String specialization,
            LocalDateTime updatedAt
    ) {}

    public record StudentProfileDto(
            Long id,
            Long userId,
            String fullName,
            String email,
            String rollNumber,
            String phone,
            String department,
            Integer graduationYear,
            LocalDate dateOfBirth,
            String gender,
            String address,
            String skills,
            String portfolioUrl,
            String linkedinUrl,
            String githubUrl,
            String bio,
            boolean hasResume,
            String resumeOriginalName,
            String resumeContentType,
            Long resumeSize,
            LocalDateTime resumeUploadedAt,
            int profileCompletion,
            boolean placed,
            String placedCompany,
            String placedRole,
            Double placedPackageLpa,
            AcademicDetailsDto academics
    ) {}

    public record StudentDashboardDto(
            String fullName,
            String rollNumber,
            String department,
            int profileCompletion,
            Double cgpa,
            Integer activeBacklogs,
            boolean hasResume,
            long openJobsCount,
            long eligibleJobsCount,
            long totalApplications,
            long shortlistedOrInterviewCount,
            long selectedCount,
            boolean placed,
            String placedCompany,
            String placedRole,
            Double placedPackageLpa,
            Map<String, Long> applicationStatusCounts,
            List<ApplicationDtos.ApplicationResponse> recentApplications,
            List<JobDtos.JobResponse> recommendedJobs
    ) {}
}

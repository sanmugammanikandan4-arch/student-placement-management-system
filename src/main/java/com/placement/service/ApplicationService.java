package com.placement.service;

import com.placement.dto.ApplicationDtos.*;
import com.placement.exception.BadRequestException;
import com.placement.exception.ConflictException;
import com.placement.exception.ResourceNotFoundException;
import com.placement.model.*;
import com.placement.repository.JobApplicationRepository;
import com.placement.repository.JobListingRepository;
import com.placement.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final JobListingRepository jobListingRepository;

    public ApplicationService(
            JobApplicationRepository jobApplicationRepository,
            StudentProfileRepository studentProfileRepository,
            JobListingRepository jobListingRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.jobListingRepository = jobListingRepository;
    }

    @Transactional
    public ApplicationResponse applyForJob(Long userId, ApplyRequest request) {
        StudentProfile profile = studentProfileRepository.findByUserIdWithDetails(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        JobListing job = jobListingRepository.findByIdWithCompany(request.jobId())
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found."));

        if (jobApplicationRepository.existsByStudentProfileIdAndJobListingId(profile.getId(), job.getId())) {
            throw new ConflictException("You have already applied for this job.");
        }

        JobService.EligibilityResult eligibility = JobService.evaluateEligibility(job, profile);
        if (!eligibility.eligible()) {
            throw new BadRequestException("You are not eligible for this job: " + eligibility.message());
        }

        JobApplication application = new JobApplication();
        application.setStudentProfile(profile);
        application.setJobListing(job);
        application.setStatus(ApplicationStatus.APPLIED);
        application.setCoverNote(trimToNull(request.coverNote()));

        jobApplicationRepository.save(application);
        return toApplicationResponse(application);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getMyApplications(Long userId) {
        StudentProfile profile = studentProfileRepository.findByUserIdWithDetails(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        return jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId()).stream()
                .map(ApplicationService::toApplicationResponse)
                .toList();
    }

    @Transactional
    public ApplicationResponse withdrawApplication(Long userId, Long applicationId) {
        StudentProfile profile = studentProfileRepository.findByUserIdWithDetails(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        JobApplication application = jobApplicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        if (!application.getStudentProfile().getId().equals(profile.getId())) {
            throw new BadRequestException("You can only withdraw your own applications.");
        }
        if (application.getStatus() == ApplicationStatus.SELECTED
                || application.getStatus() == ApplicationStatus.REJECTED
                || application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new BadRequestException("Cannot withdraw an application with status: " + application.getStatus());
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        jobApplicationRepository.save(application);
        return toApplicationResponse(application);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAllApplicationsForAdmin(Long jobId, ApplicationStatus status, String search) {
        String q = search == null ? "" : search.trim().toLowerCase();
        return jobApplicationRepository.findAllWithDetails().stream()
                .filter(a -> jobId == null || a.getJobListing().getId().equals(jobId))
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> q.isEmpty()
                        || a.getStudentProfile().getUser().getFullName().toLowerCase().contains(q)
                        || (a.getStudentProfile().getRollNumber() != null
                            && a.getStudentProfile().getRollNumber().toLowerCase().contains(q))
                        || a.getJobListing().getTitle().toLowerCase().contains(q)
                        || a.getJobListing().getCompany().getName().toLowerCase().contains(q))
                .map(ApplicationService::toApplicationResponse)
                .toList();
    }

    @Transactional
    public ApplicationResponse updateApplicationStatus(Long applicationId, UpdateApplicationStatusRequest request) {
        JobApplication application = jobApplicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        application.setStatus(request.status());
        application.setAdminRemarks(trimToNull(request.adminRemarks()));
        application.setInterviewDate(request.interviewDate());

        jobApplicationRepository.save(application);
        return toApplicationResponse(application);
    }

    public static ApplicationResponse toApplicationResponse(JobApplication app) {
        StudentProfile sp = app.getStudentProfile();
        AcademicDetails ac = sp.getAcademicDetails();
        JobListing job = app.getJobListing();

        return new ApplicationResponse(
                app.getId(),
                job.getId(),
                job.getTitle(),
                job.getCompany().getName(),
                job.getLocation(),
                job.getPackageLpa(),
                job.getSalaryDisplay(),
                sp.getId(),
                sp.getUser().getFullName(),
                sp.getUser().getEmail(),
                sp.getRollNumber(),
                sp.getDepartment(),
                ac != null ? ac.getCgpa() : null,
                ac != null ? ac.getActiveBacklogs() : null,
                sp.getResumeFileName() != null,
                sp.getResumeOriginalName(),
                app.getStatus(),
                app.getCoverNote(),
                app.getAdminRemarks(),
                app.getInterviewDate(),
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

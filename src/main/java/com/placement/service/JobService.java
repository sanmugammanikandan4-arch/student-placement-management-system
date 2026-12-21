package com.placement.service;

import com.placement.dto.JobDtos.*;
import com.placement.exception.ResourceNotFoundException;
import com.placement.model.*;
import com.placement.repository.CompanyRepository;
import com.placement.repository.JobApplicationRepository;
import com.placement.repository.JobListingRepository;
import com.placement.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
public class JobService {

    private final JobListingRepository jobListingRepository;
    private final CompanyRepository companyRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final JobApplicationRepository jobApplicationRepository;

    public JobService(
            JobListingRepository jobListingRepository,
            CompanyRepository companyRepository,
            StudentProfileRepository studentProfileRepository,
            JobApplicationRepository jobApplicationRepository) {
        this.jobListingRepository = jobListingRepository;
        this.companyRepository = companyRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Transactional(readOnly = true)
    public List<JobResponse> getJobs(Long viewerUserId, Role viewerRole, String search, JobStatus status, JobType roleType, boolean eligibleOnly) {
        StudentProfile studentProfile = viewerRole == Role.STUDENT
                ? studentProfileRepository.findByUserIdWithDetails(viewerUserId).orElse(null)
                : null;

        Map<Long, JobApplication> myAppsByJobId = new HashMap<>();
        if (studentProfile != null) {
            for (JobApplication app : jobApplicationRepository.findByStudentProfileIdWithDetails(studentProfile.getId())) {
                myAppsByJobId.put(app.getJobListing().getId(), app);
            }
        }

        String q = search == null ? "" : search.trim().toLowerCase();
        return jobListingRepository.findAllWithCompanyOrderByCreatedAtDesc().stream()
                .filter(j -> status == null || j.getStatus() == status)
                .filter(j -> roleType == null || j.getRoleType() == roleType)
                .filter(j -> q.isEmpty()
                        || j.getTitle().toLowerCase().contains(q)
                        || j.getCompany().getName().toLowerCase().contains(q)
                        || j.getLocation().toLowerCase().contains(q)
                        || (j.getRequiredSkills() != null && j.getRequiredSkills().toLowerCase().contains(q)))
                .map(job -> {
                    EligibilityResult eligibility = studentProfile != null
                            ? evaluateEligibility(job, studentProfile)
                            : new EligibilityResult(true, "Admin view");
                    JobApplication existing = myAppsByJobId.get(job.getId());
                    long appCount = jobApplicationRepository.countByJobListingId(job.getId());
                    return toJobResponse(job, appCount, eligibility, existing);
                })
                .filter(resp -> !eligibleOnly || resp.eligible())
                .toList();
    }

    @Transactional(readOnly = true)
    public JobResponse getJobById(Long jobId, Long viewerUserId, Role viewerRole) {
        JobListing job = jobListingRepository.findByIdWithCompany(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found with ID: " + jobId));

        StudentProfile studentProfile = viewerRole == Role.STUDENT
                ? studentProfileRepository.findByUserIdWithDetails(viewerUserId).orElse(null)
                : null;

        EligibilityResult eligibility = studentProfile != null
                ? evaluateEligibility(job, studentProfile)
                : new EligibilityResult(true, "Admin view");

        JobApplication existing = studentProfile != null
                ? jobApplicationRepository.findByStudentProfileIdAndJobListingId(studentProfile.getId(), jobId).orElse(null)
                : null;

        long appCount = jobApplicationRepository.countByJobListingId(job.getId());
        return toJobResponse(job, appCount, eligibility, existing);
    }

    @Transactional
    public JobResponse createJob(JobRequest request) {
        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + request.companyId()));
        JobListing job = new JobListing();
        applyRequest(job, company, request);
        job.setStatus(request.status() != null ? request.status() : JobStatus.OPEN);
        jobListingRepository.save(job);
        return toJobResponse(job, 0L, new EligibilityResult(true, "Admin view"), null);
    }

    @Transactional
    public JobResponse updateJob(Long id, JobRequest request) {
        JobListing job = jobListingRepository.findByIdWithCompany(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found with ID: " + id));
        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Company not found with ID: " + request.companyId()));
        applyRequest(job, company, request);
        if (request.status() != null) {
            job.setStatus(request.status());
        }
        jobListingRepository.save(job);
        long appCount = jobApplicationRepository.countByJobListingId(job.getId());
        return toJobResponse(job, appCount, new EligibilityResult(true, "Admin view"), null);
    }

    @Transactional
    public JobResponse updateJobStatus(Long id, JobStatus status) {
        JobListing job = jobListingRepository.findByIdWithCompany(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found with ID: " + id));
        job.setStatus(status);
        jobListingRepository.save(job);
        long appCount = jobApplicationRepository.countByJobListingId(job.getId());
        return toJobResponse(job, appCount, new EligibilityResult(true, "Admin view"), null);
    }

    @Transactional
    public void deleteJob(Long id) {
        JobListing job = jobListingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job listing not found with ID: " + id));
        jobListingRepository.delete(job);
    }

    private void applyRequest(JobListing job, Company company, JobRequest request) {
        job.setCompany(company);
        job.setTitle(request.title().trim());
        job.setRoleType(request.roleType());
        job.setLocation(request.location().trim());
        job.setPackageLpa(request.packageLpa());
        String salaryDisplay = request.salaryDisplay() != null && !request.salaryDisplay().trim().isEmpty()
                ? request.salaryDisplay().trim()
                : String.format(Locale.US, "%.2f LPA", request.packageLpa());
        job.setSalaryDisplay(salaryDisplay);
        job.setMinCgpa(request.minCgpa());
        job.setMaxActiveBacklogs(request.maxActiveBacklogs());
        job.setEligibleDepartments(request.eligibleDepartments().trim());
        job.setRequiredSkills(trimToNull(request.requiredSkills()));
        job.setDescription(request.description().trim());
        job.setApplicationDeadline(request.applicationDeadline());
        job.setOpenings(request.openings());
    }

    public static EligibilityResult evaluateEligibility(JobListing job, StudentProfile profile) {
        List<String> reasons = new ArrayList<>();

        if (job.getStatus() != JobStatus.OPEN) {
            reasons.add("Job is currently closed");
        }
        if (job.getApplicationDeadline() != null && job.getApplicationDeadline().isBefore(LocalDate.now())) {
            reasons.add("Application deadline has passed");
        }

        AcademicDetails ac = profile.getAcademicDetails();
        double cgpa = ac != null && ac.getCgpa() != null ? ac.getCgpa() : 0.0;
        int backlogs = ac != null && ac.getActiveBacklogs() != null ? ac.getActiveBacklogs() : 0;

        if (cgpa < job.getMinCgpa()) {
            reasons.add(String.format(Locale.US, "Requires CGPA >= %.2f (yours: %.2f)", job.getMinCgpa(), cgpa));
        }
        if (backlogs > job.getMaxActiveBacklogs()) {
            reasons.add("Max active backlogs allowed: " + job.getMaxActiveBacklogs() + " (yours: " + backlogs + ")");
        }

        String eligibleDepts = job.getEligibleDepartments();
        if (eligibleDepts != null && !eligibleDepts.isBlank() && !eligibleDepts.trim().equalsIgnoreCase("ALL")) {
            String studentDept = profile.getDepartment() == null ? "" : profile.getDepartment().trim();
            boolean matches = Arrays.stream(eligibleDepts.split(","))
                    .map(String::trim)
                    .anyMatch(d -> d.equalsIgnoreCase("ALL") || d.equalsIgnoreCase(studentDept));
            if (!matches) {
                reasons.add("Open to departments: " + eligibleDepts);
            }
        }

        if (reasons.isEmpty()) {
            return new EligibilityResult(true, "Eligible to apply");
        }
        return new EligibilityResult(false, String.join("; ", reasons));
    }

    public static JobResponse toJobResponse(
            JobListing job,
            long applicationCount,
            EligibilityResult eligibility,
            JobApplication existingApplication) {
        return new JobResponse(
                job.getId(),
                job.getCompany().getId(),
                job.getCompany().getName(),
                job.getCompany().getIndustry(),
                job.getTitle(),
                job.getRoleType(),
                job.getLocation(),
                job.getPackageLpa(),
                job.getSalaryDisplay(),
                job.getMinCgpa(),
                job.getMaxActiveBacklogs(),
                job.getEligibleDepartments(),
                job.getRequiredSkills(),
                job.getDescription(),
                job.getApplicationDeadline(),
                job.getStatus(),
                job.getOpenings(),
                applicationCount,
                eligibility.eligible(),
                eligibility.message(),
                existingApplication != null,
                existingApplication != null ? existingApplication.getStatus() : null,
                job.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record EligibilityResult(boolean eligible, String message) {}
}

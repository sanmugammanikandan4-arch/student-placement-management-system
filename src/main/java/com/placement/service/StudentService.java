package com.placement.service;

import com.placement.dto.ApplicationDtos.ApplicationResponse;
import com.placement.dto.JobDtos.JobResponse;
import com.placement.dto.StudentDtos.*;
import com.placement.exception.BadRequestException;
import com.placement.exception.ConflictException;
import com.placement.exception.ResourceNotFoundException;
import com.placement.model.*;
import com.placement.repository.JobApplicationRepository;
import com.placement.repository.JobListingRepository;
import com.placement.repository.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class StudentService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final long MAX_RESUME_BYTES = 5L * 1024L * 1024L;

    private final StudentProfileRepository studentProfileRepository;
    private final JobListingRepository jobListingRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final Path resumeStorageDir;

    public StudentService(
            StudentProfileRepository studentProfileRepository,
            JobListingRepository jobListingRepository,
            JobApplicationRepository jobApplicationRepository,
            @Value("${app.upload.resume-dir:./uploads/resumes}") String resumeDir) {
        this.studentProfileRepository = studentProfileRepository;
        this.jobListingRepository = jobListingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.resumeStorageDir = Paths.get(resumeDir).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public StudentProfileDto getMyProfile(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        List<JobApplication> apps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        return toStudentProfileDto(profile, apps);
    }

    @Transactional
    public StudentProfileDto updateMyProfile(Long userId, UpdateProfileRequest request) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        String rollNumber = request.rollNumber().trim().toUpperCase();

        if (studentProfileRepository.existsByRollNumberIgnoreCaseAndIdNot(rollNumber, profile.getId())) {
            throw new ConflictException("Another student is already using roll number " + rollNumber + ".");
        }

        profile.getUser().setFullName(request.fullName().trim());
        profile.setRollNumber(rollNumber);
        profile.setPhone(trimToNull(request.phone()));
        profile.setDepartment(request.department().trim());
        profile.setGraduationYear(request.graduationYear());
        profile.setDateOfBirth(request.dateOfBirth());
        profile.setGender(trimToNull(request.gender()));
        profile.setAddress(trimToNull(request.address()));
        profile.setSkills(trimToNull(request.skills()));
        profile.setPortfolioUrl(trimToNull(request.portfolioUrl()));
        profile.setLinkedinUrl(trimToNull(request.linkedinUrl()));
        profile.setGithubUrl(trimToNull(request.githubUrl()));
        profile.setBio(trimToNull(request.bio()));

        studentProfileRepository.save(profile);
        List<JobApplication> apps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        return toStudentProfileDto(profile, apps);
    }

    @Transactional
    public StudentProfileDto updateMyAcademics(Long userId, UpdateAcademicsRequest request) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        AcademicDetails academics = profile.getAcademicDetails();
        if (academics == null) {
            academics = new AcademicDetails();
            academics.setStudentProfile(profile);
            profile.setAcademicDetails(academics);
        }

        if (request.totalBacklogs() != null && request.activeBacklogs() != null
                && request.totalBacklogs() < request.activeBacklogs()) {
            throw new BadRequestException("Total backlogs cannot be less than active backlogs.");
        }

        academics.setTenthPercentage(request.tenthPercentage());
        academics.setTenthBoard(trimToNull(request.tenthBoard()));
        academics.setTenthPassingYear(request.tenthPassingYear());
        academics.setTwelfthPercentage(request.twelfthPercentage());
        academics.setTwelfthBoard(trimToNull(request.twelfthBoard()));
        academics.setTwelfthPassingYear(request.twelfthPassingYear());
        academics.setCgpa(request.cgpa());
        academics.setCurrentSemester(request.currentSemester());
        academics.setActiveBacklogs(request.activeBacklogs());
        academics.setTotalBacklogs(request.totalBacklogs() != null ? request.totalBacklogs() : request.activeBacklogs());
        academics.setDegree(request.degree().trim());
        academics.setSpecialization(trimToNull(request.specialization()));

        studentProfileRepository.save(profile);
        List<JobApplication> apps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        return toStudentProfileDto(profile, apps);
    }

    @Transactional
    public StudentProfileDto uploadResume(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a resume file to upload.");
        }
        if (file.getSize() > MAX_RESUME_BYTES) {
            throw new BadRequestException("Resume file size must not exceed 5MB.");
        }

        String originalName = file.getOriginalFilename() == null ? "resume.pdf" : Paths.get(file.getOriginalFilename()).getFileName().toString();
        String ext = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Only PDF, DOC, and DOCX files are allowed for resumes.");
        }

        StudentProfile profile = getProfileEntityByUserId(userId);

        try {
            Files.createDirectories(resumeStorageDir);
            deletePhysicalFileIfPresent(profile.getResumeFileName());

            String safeStoredName = "resume_" + profile.getId() + "_" + UUID.randomUUID() + "." + ext;
            Path targetPath = resumeStorageDir.resolve(safeStoredName).normalize();
            if (!targetPath.startsWith(resumeStorageDir)) {
                throw new BadRequestException("Invalid resume path.");
            }
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            profile.setResumeFileName(safeStoredName);
            profile.setResumeOriginalName(originalName);
            profile.setResumeContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
            profile.setResumeSize(file.getSize());
            profile.setResumeUploadedAt(LocalDateTime.now());
            studentProfileRepository.save(profile);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store resume file: " + ex.getMessage());
        }

        List<JobApplication> apps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        return toStudentProfileDto(profile, apps);
    }

    @Transactional
    public StudentProfileDto deleteResume(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        deletePhysicalFileIfPresent(profile.getResumeFileName());
        profile.setResumeFileName(null);
        profile.setResumeOriginalName(null);
        profile.setResumeContentType(null);
        profile.setResumeSize(null);
        profile.setResumeUploadedAt(null);
        studentProfileRepository.save(profile);

        List<JobApplication> apps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        return toStudentProfileDto(profile, apps);
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResumeByUserId(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        return loadResumeResource(profile);
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResumeByStudentProfileId(Long studentProfileId) {
        StudentProfile profile = studentProfileRepository.findByIdWithDetails(studentProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        return loadResumeResource(profile);
    }

    @Transactional(readOnly = true)
    public StudentDashboardDto getStudentDashboard(Long userId) {
        StudentProfile profile = getProfileEntityByUserId(userId);
        AcademicDetails academics = profile.getAcademicDetails();
        List<JobApplication> myApps = jobApplicationRepository.findByStudentProfileIdWithDetails(profile.getId());
        List<JobListing> allJobs = jobListingRepository.findAllWithCompanyOrderByCreatedAtDesc();

        Map<Long, JobApplication> appByJobId = new HashMap<>();
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            statusCounts.put(s.name(), 0L);
        }
        for (JobApplication app : myApps) {
            appByJobId.put(app.getJobListing().getId(), app);
            statusCounts.merge(app.getStatus().name(), 1L, Long::sum);
        }

        long openJobsCount = 0;
        long eligibleJobsCount = 0;
        List<JobResponse> recommended = new ArrayList<>();

        for (JobListing job : allJobs) {
            if (job.getStatus() == JobStatus.OPEN) {
                openJobsCount++;
                JobService.EligibilityResult eligibility = JobService.evaluateEligibility(job, profile);
                if (eligibility.eligible()) {
                    eligibleJobsCount++;
                    if (recommended.size() < 4 && !appByJobId.containsKey(job.getId())) {
                        JobApplication existing = appByJobId.get(job.getId());
                        long appCount = jobApplicationRepository.countByJobListingId(job.getId());
                        recommended.add(JobService.toJobResponse(job, appCount, eligibility, existing));
                    }
                }
            }
        }

        Optional<JobApplication> selectedApp = myApps.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SELECTED)
                .findFirst();

        long shortlistedOrInterview = statusCounts.getOrDefault(ApplicationStatus.SHORTLISTED.name(), 0L)
                + statusCounts.getOrDefault(ApplicationStatus.INTERVIEW_SCHEDULED.name(), 0L);

        List<ApplicationResponse> recentApps = myApps.stream()
                .limit(5)
                .map(ApplicationService::toApplicationResponse)
                .toList();

        return new StudentDashboardDto(
                profile.getUser().getFullName(),
                profile.getRollNumber(),
                profile.getDepartment(),
                calculateProfileCompletion(profile),
                academics != null ? academics.getCgpa() : null,
                academics != null ? academics.getActiveBacklogs() : 0,
                profile.getResumeFileName() != null,
                openJobsCount,
                eligibleJobsCount,
                myApps.size(),
                shortlistedOrInterview,
                statusCounts.getOrDefault(ApplicationStatus.SELECTED.name(), 0L),
                selectedApp.isPresent(),
                selectedApp.map(a -> a.getJobListing().getCompany().getName()).orElse(null),
                selectedApp.map(a -> a.getJobListing().getTitle()).orElse(null),
                selectedApp.map(a -> a.getJobListing().getPackageLpa()).orElse(null),
                statusCounts,
                recentApps,
                recommended
        );
    }

    @Transactional(readOnly = true)
    public List<StudentProfileDto> getAllStudentsForAdmin(String search) {
        List<StudentProfile> profiles = studentProfileRepository.findAllWithDetails();
        List<JobApplication> allApplications = jobApplicationRepository.findAllWithDetails();
        Map<Long, List<JobApplication>> appsByStudent = new HashMap<>();
        for (JobApplication app : allApplications) {
            appsByStudent.computeIfAbsent(app.getStudentProfile().getId(), k -> new ArrayList<>()).add(app);
        }

        String q = search == null ? "" : search.trim().toLowerCase();
        return profiles.stream()
                .filter(sp -> q.isEmpty()
                        || sp.getUser().getFullName().toLowerCase().contains(q)
                        || (sp.getRollNumber() != null && sp.getRollNumber().toLowerCase().contains(q))
                        || (sp.getDepartment() != null && sp.getDepartment().toLowerCase().contains(q))
                        || sp.getUser().getEmail().toLowerCase().contains(q))
                .map(sp -> toStudentProfileDto(sp, appsByStudent.getOrDefault(sp.getId(), List.of())))
                .toList();
    }

    public StudentProfile getProfileEntityByUserId(Long userId) {
        return studentProfileRepository.findByUserIdWithDetails(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    public StudentProfileDto toStudentProfileDto(StudentProfile profile, List<JobApplication> apps) {
        AcademicDetails ac = profile.getAcademicDetails();
        AcademicDetailsDto acDto = ac == null ? null : new AcademicDetailsDto(
                ac.getTenthPercentage(),
                ac.getTenthBoard(),
                ac.getTenthPassingYear(),
                ac.getTwelfthPercentage(),
                ac.getTwelfthBoard(),
                ac.getTwelfthPassingYear(),
                ac.getCgpa(),
                ac.getCurrentSemester(),
                ac.getActiveBacklogs(),
                ac.getTotalBacklogs(),
                ac.getDegree(),
                ac.getSpecialization(),
                ac.getUpdatedAt()
        );

        Optional<JobApplication> selected = apps.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SELECTED)
                .findFirst();

        return new StudentProfileDto(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFullName(),
                profile.getUser().getEmail(),
                profile.getRollNumber(),
                profile.getPhone(),
                profile.getDepartment(),
                profile.getGraduationYear(),
                profile.getDateOfBirth(),
                profile.getGender(),
                profile.getAddress(),
                profile.getSkills(),
                profile.getPortfolioUrl(),
                profile.getLinkedinUrl(),
                profile.getGithubUrl(),
                profile.getBio(),
                profile.getResumeFileName() != null,
                profile.getResumeOriginalName(),
                profile.getResumeContentType(),
                profile.getResumeSize(),
                profile.getResumeUploadedAt(),
                calculateProfileCompletion(profile),
                selected.isPresent(),
                selected.map(a -> a.getJobListing().getCompany().getName()).orElse(null),
                selected.map(a -> a.getJobListing().getTitle()).orElse(null),
                selected.map(a -> a.getJobListing().getPackageLpa()).orElse(null),
                acDto
        );
    }

    public static int calculateProfileCompletion(StudentProfile sp) {
        int score = 0;
        if (hasText(sp.getUser().getFullName())) score += 10;
        if (hasText(sp.getRollNumber())) score += 10;
        if (hasText(sp.getPhone())) score += 10;
        if (hasText(sp.getDepartment())) score += 10;
        if (sp.getGraduationYear() != null) score += 5;
        if (hasText(sp.getSkills())) score += 10;
        if (hasText(sp.getBio())) score += 5;
        if (hasText(sp.getLinkedinUrl()) || hasText(sp.getGithubUrl()) || hasText(sp.getPortfolioUrl())) score += 5;
        if (sp.getResumeFileName() != null) score += 15;

        AcademicDetails ac = sp.getAcademicDetails();
        if (ac != null) {
            if (ac.getCgpa() != null && ac.getCgpa() > 0) score += 10;
            if (ac.getTenthPercentage() != null) score += 5;
            if (ac.getTwelfthPercentage() != null) score += 5;
        }
        return Math.min(100, score);
    }

    private ResumeDownload loadResumeResource(StudentProfile profile) {
        if (profile.getResumeFileName() == null) {
            throw new ResourceNotFoundException("No resume has been uploaded yet.");
        }
        try {
            Path filePath = resumeStorageDir.resolve(profile.getResumeFileName()).normalize();
            if (!filePath.startsWith(resumeStorageDir) || !Files.exists(filePath)) {
                throw new ResourceNotFoundException("Resume file was not found on the server.");
            }
            Resource resource = new UrlResource(filePath.toUri());
            return new ResumeDownload(
                    resource,
                    profile.getResumeOriginalName() != null ? profile.getResumeOriginalName() : "resume.pdf",
                    profile.getResumeContentType() != null ? profile.getResumeContentType() : "application/pdf"
            );
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Could not read resume file.");
        }
    }

    private void deletePhysicalFileIfPresent(String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) {
            return;
        }
        try {
            Path existing = resumeStorageDir.resolve(storedFileName).normalize();
            if (existing.startsWith(resumeStorageDir)) {
                Files.deleteIfExists(existing);
            }
        } catch (IOException ignored) {
        }
    }

    private static String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record ResumeDownload(Resource resource, String originalName, String contentType) {}
}

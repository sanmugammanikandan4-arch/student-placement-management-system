package com.placement.controller;

import com.placement.dto.ApplicationDtos.ApplicationResponse;
import com.placement.dto.ApplicationDtos.UpdateApplicationStatusRequest;
import com.placement.dto.CompanyDtos.CompanyRequest;
import com.placement.dto.CompanyDtos.CompanyResponse;
import com.placement.dto.JobDtos.JobRequest;
import com.placement.dto.JobDtos.JobResponse;
import com.placement.dto.JobDtos.JobStatusUpdateRequest;
import com.placement.dto.ReportDtos.AdminDashboardDto;
import com.placement.dto.ReportDtos.PlacementReportDto;
import com.placement.dto.StudentDtos.StudentProfileDto;
import com.placement.model.ApplicationStatus;
import com.placement.security.CustomUserDetails;
import com.placement.service.*;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminReportService adminReportService;
    private final CompanyService companyService;
    private final JobService jobService;
    private final ApplicationService applicationService;
    private final StudentService studentService;

    public AdminController(
            AdminReportService adminReportService,
            CompanyService companyService,
            JobService jobService,
            ApplicationService applicationService,
            StudentService studentService) {
        this.adminReportService = adminReportService;
        this.companyService = companyService;
        this.jobService = jobService;
        this.applicationService = applicationService;
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDto> getDashboard() {
        return ResponseEntity.ok(adminReportService.getAdminDashboard());
    }

    @GetMapping("/companies")
    public ResponseEntity<List<CompanyResponse>> getCompanies(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(companyService.getAllCompanies(q));
    }

    @PostMapping("/companies")
    public ResponseEntity<CompanyResponse> createCompany(@Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(companyService.createCompany(request));
    }

    @PutMapping("/companies/{id}")
    public ResponseEntity<CompanyResponse> updateCompany(
            @PathVariable Long id,
            @Valid @RequestBody CompanyRequest request) {
        return ResponseEntity.ok(companyService.updateCompany(id, request));
    }

    @DeleteMapping("/companies/{id}")
    public ResponseEntity<Map<String, String>> deleteCompany(@PathVariable Long id) {
        companyService.deleteCompany(id);
        return ResponseEntity.ok(Map.of("message", "Company deleted successfully."));
    }

    @GetMapping("/jobs")
    public ResponseEntity<List<JobResponse>> getAdminJobs(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(jobService.getJobs(user.getUserId(), user.getRole(), q, null, null, false));
    }

    @PostMapping("/jobs")
    public ResponseEntity<JobResponse> createJob(@Valid @RequestBody JobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(request));
    }

    @PutMapping("/jobs/{id}")
    public ResponseEntity<JobResponse> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody JobRequest request) {
        return ResponseEntity.ok(jobService.updateJob(id, request));
    }

    @PatchMapping("/jobs/{id}/status")
    public ResponseEntity<JobResponse> updateJobStatus(
            @PathVariable Long id,
            @Valid @RequestBody JobStatusUpdateRequest request) {
        return ResponseEntity.ok(jobService.updateJobStatus(id, request.status()));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<Map<String, String>> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.ok(Map.of("message", "Job listing deleted successfully."));
    }

    @GetMapping("/applications")
    public ResponseEntity<List<ApplicationResponse>> getApplications(
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) String q) {
        return ResponseEntity.ok(applicationService.getAllApplicationsForAdmin(jobId, status, q));
    }

    @PutMapping("/applications/{id}/status")
    public ResponseEntity<ApplicationResponse> updateApplicationStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApplicationStatusRequest request) {
        return ResponseEntity.ok(applicationService.updateApplicationStatus(id, request));
    }

    @GetMapping("/students")
    public ResponseEntity<List<StudentProfileDto>> getStudents(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(studentService.getAllStudentsForAdmin(q));
    }

    @GetMapping("/students/{studentProfileId}/resume")
    public ResponseEntity<Resource> downloadStudentResume(@PathVariable Long studentProfileId) {
        StudentService.ResumeDownload download = studentService.downloadResumeByStudentProfileId(studentProfileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.originalName() + "\"")
                .body(download.resource());
    }

    @GetMapping("/reports")
    public ResponseEntity<PlacementReportDto> getReports() {
        return ResponseEntity.ok(adminReportService.getPlacementReport());
    }

    @GetMapping("/reports/export.csv")
    public ResponseEntity<byte[]> exportReportCsv() {
        String csv = adminReportService.exportPlacementReportCsv();
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"placement-report.csv\"")
                .body(bytes);
    }
}

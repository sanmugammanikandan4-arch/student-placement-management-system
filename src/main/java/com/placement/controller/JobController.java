package com.placement.controller;

import com.placement.dto.JobDtos.JobResponse;
import com.placement.model.JobStatus;
import com.placement.model.JobType;
import com.placement.security.CustomUserDetails;
import com.placement.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> getJobs(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) JobType roleType,
            @RequestParam(defaultValue = "false") boolean eligibleOnly) {
        return ResponseEntity.ok(jobService.getJobs(user.getUserId(), user.getRole(), q, status, roleType, eligibleOnly));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getJobById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(jobService.getJobById(id, user.getUserId(), user.getRole()));
    }
}

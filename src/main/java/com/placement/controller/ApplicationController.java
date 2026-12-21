package com.placement.controller;

import com.placement.dto.ApplicationDtos.ApplicationResponse;
import com.placement.dto.ApplicationDtos.ApplyRequest;
import com.placement.security.CustomUserDetails;
import com.placement.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> apply(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody ApplyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.applyForJob(user.getUserId(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ApplicationResponse>> getMyApplications(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.getMyApplications(user.getUserId()));
    }

    @PutMapping("/{id}/withdraw")
    public ResponseEntity<ApplicationResponse> withdraw(
            @AuthenticationPrincipal CustomUserDetails user,
            @PathVariable Long id) {
        return ResponseEntity.ok(applicationService.withdrawApplication(user.getUserId(), id));
    }
}

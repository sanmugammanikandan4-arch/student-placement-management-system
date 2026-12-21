package com.placement.controller;

import com.placement.dto.StudentDtos.*;
import com.placement.security.CustomUserDetails;
import com.placement.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<StudentDashboardDto> getDashboard(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(studentService.getStudentDashboard(user.getUserId()));
    }

    @GetMapping("/profile")
    public ResponseEntity<StudentProfileDto> getProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(studentService.getMyProfile(user.getUserId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<StudentProfileDto> updateProfile(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(studentService.updateMyProfile(user.getUserId(), request));
    }

    @PutMapping("/academics")
    public ResponseEntity<StudentProfileDto> updateAcademics(
            @AuthenticationPrincipal CustomUserDetails user,
            @Valid @RequestBody UpdateAcademicsRequest request) {
        return ResponseEntity.ok(studentService.updateMyAcademics(user.getUserId(), request));
    }

    @PostMapping(value = "/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StudentProfileDto> uploadResume(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(studentService.uploadResume(user.getUserId(), file));
    }

    @GetMapping("/resume")
    public ResponseEntity<Resource> downloadMyResume(@AuthenticationPrincipal CustomUserDetails user) {
        StudentService.ResumeDownload download = studentService.downloadResumeByUserId(user.getUserId());
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + download.originalName() + "\"")
                .body(download.resource());
    }

    @DeleteMapping("/resume")
    public ResponseEntity<StudentProfileDto> deleteResume(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(studentService.deleteResume(user.getUserId()));
    }
}

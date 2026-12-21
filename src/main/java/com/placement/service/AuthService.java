package com.placement.service;

import com.placement.dto.AuthDtos.*;
import com.placement.exception.BadRequestException;
import com.placement.exception.ConflictException;
import com.placement.model.AcademicDetails;
import com.placement.model.Role;
import com.placement.model.StudentProfile;
import com.placement.model.User;
import com.placement.repository.StudentProfileRepository;
import com.placement.repository.UserRepository;
import com.placement.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Transactional
    public UserResponse registerStudent(
            RegisterRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String email = request.email().trim().toLowerCase();
        String rollNumber = request.rollNumber().trim().toUpperCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        if (studentProfileRepository.existsByRollNumberIgnoreCase(rollNumber)) {
            throw new ConflictException("A student with this roll number is already registered.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        user.setEnabled(true);

        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setRollNumber(rollNumber);
        profile.setDepartment(request.department().trim());
        profile.setGraduationYear(request.graduationYear());
        profile.setPhone(trimToNull(request.phone()));

        AcademicDetails academics = new AcademicDetails();
        academics.setStudentProfile(profile);
        academics.setCgpa(0.0);
        academics.setCurrentSemester(1);
        academics.setActiveBacklogs(0);
        academics.setTotalBacklogs(0);
        academics.setDegree("B.Tech");
        academics.setSpecialization(request.department().trim());

        profile.setAcademicDetails(academics);
        user.setStudentProfile(profile);

        userRepository.save(user);

        authenticateSession(email, request.password(), httpRequest, httpResponse);
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), true);
    }

    public UserResponse login(
            LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        String email = request.email().trim().toLowerCase();
        Authentication auth = authenticateSession(email, request.password(), httpRequest, httpResponse);
        CustomUserDetails principal = (CustomUserDetails) auth.getPrincipal();

        if (request.expectedRole() != null && principal.getRole() != request.expectedRole()) {
            SecurityContextHolder.clearContext();
            if (httpRequest.getSession(false) != null) {
                httpRequest.getSession(false).invalidate();
            }
            throw new BadRequestException("Please use the " + principal.getRole().name() + " login tab for this account.");
        }

        return new UserResponse(
                principal.getUserId(),
                principal.getFullName(),
                principal.getEmail(),
                principal.getRole(),
                true
        );
    }

    public void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        if (request.getSession(false) != null) {
            request.getSession(false).invalidate();
        }
    }

    public UserResponse getCurrentUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof CustomUserDetails principal)) {
            return new UserResponse(null, null, null, null, false);
        }
        return new UserResponse(
                principal.getUserId(),
                principal.getFullName(),
                principal.getEmail(),
                principal.getRole(),
                true
        );
    }

    private Authentication authenticateSession(
            String email,
            String rawPassword,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, rawPassword)
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);
        return authentication;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

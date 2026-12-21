package com.placement.dto;

import com.placement.model.Role;
import jakarta.validation.constraints.*;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters.")
            String password,

            @NotBlank(message = "Roll number is required.")
            @Size(min = 2, max = 40, message = "Roll number must be between 2 and 40 characters.")
            String rollNumber,

            @NotBlank(message = "Department is required.")
            String department,

            @NotNull(message = "Graduation year is required.")
            @Min(value = 2020, message = "Graduation year must be 2020 or later.")
            @Max(value = 2035, message = "Graduation year must be 2035 or earlier.")
            Integer graduationYear,

            @Pattern(regexp = "^[0-9+\\-\\s()]{7,20}$", message = "Please enter a valid phone number.")
            String phone
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Please enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            String password,

            Role expectedRole
    ) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            Role role,
            boolean authenticated
    ) {}
}

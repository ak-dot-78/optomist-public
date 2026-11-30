package com.optomist.backend_app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;

public record RegisterRequest(
    @NotBlank(message = "Name is required")
    String name, 
    @NotBlank(message = "Email is required")
    @Email(message = "Email format is invalid")
    String email, 
    @NotBlank(message = "Password is required")
    String password, 
    @NotBlank(message = "Date of birth is required")
    String dateOfBirth
) {}
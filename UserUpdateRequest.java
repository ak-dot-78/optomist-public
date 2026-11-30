package com.optomist.backend_app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;

public record UserUpdateRequest(
    @NotBlank(message = "Name is required")
    String name,
    @NotBlank(message = "Email is required")
    @Email(message = "Email format is invalid")
    String email,
    Boolean emailVerified,
    String password
) {}
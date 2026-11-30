package com.optomist.backend_app.dto;

import jakarta.validation.constraints.NotBlank;

public record UserUpdatePasswordRequest(
    @NotBlank(message = "Current password is required")
    String currentPassword,
    @NotBlank(message = "New password is required")
    String newPassword
) {}
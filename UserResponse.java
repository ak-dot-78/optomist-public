package com.optomist.backend_app.dto;

import com.optomist.backend_app.model.enums.Role;
import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String name,
    String email,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    Boolean emailVerified,
    Role role
) {}
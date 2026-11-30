package com.optomist.backend_app.dto;

public record AuthResponse(
    boolean success, 
    String message
) {}
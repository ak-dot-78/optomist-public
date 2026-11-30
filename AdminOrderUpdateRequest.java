package com.optomist.backend_app.dto;

import java.util.UUID;

import com.optomist.backend_app.model.enums.OrderStatus;

public record AdminOrderUpdateRequest(
        OrderStatus status,
        String error,
        String notes) {
}

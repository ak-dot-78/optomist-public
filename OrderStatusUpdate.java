package com.optomist.backend_app.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.optomist.backend_app.model.enums.OrderStatus;

public record OrderStatusUpdate(
        UUID orderId,
        OrderStatus status,
        BigDecimal finalPrice,
        LocalDateTime tradedAt) {
}

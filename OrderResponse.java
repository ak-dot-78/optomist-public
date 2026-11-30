package com.optomist.backend_app.dto;

import com.optomist.backend_app.model.enums.OrderStatus;
import com.optomist.backend_app.model.Order;

public record OrderResponse(
    OrderStatus status,
    Order order,
    String message
) {}
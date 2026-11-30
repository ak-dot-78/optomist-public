package com.optomist.backend_app.model.enums;

public enum OrderStatus {
    PROCESSING,
    PENDING,
    PENDING_MARKET_CLOSE,
    PENDING_SCHEDULED,
    PENDING_LIMIT,
    VALIDATED,
    SUCCESSFUL,
    REJECTED,
    CANCELED
}
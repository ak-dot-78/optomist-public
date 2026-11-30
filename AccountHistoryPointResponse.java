package com.optomist.backend_app.dto;

import java.math.BigDecimal;

public record AccountHistoryPointResponse(
        String label,
        BigDecimal value) {
}

package com.optomist.backend_app.dto;

import java.util.List;
import java.math.BigDecimal;

public record AccountResponse(
        List<HoldingResponse> holdings,
        BigDecimal accountValue) {
}

package com.optomist.backend_app.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

public record HoldingResponse(
        UUID id,
        BigDecimal quantity,
        BigDecimal purchasePrice,
        LocalDateTime purchaseAt,
        BigDecimal value,
        InstrumentResponse instrument) {
}

package com.optomist.backend_app.dto;

import java.math.BigDecimal;

public record AccountSummaryResponse(
    BigDecimal investedValue,
    BigDecimal accountValue
) {}

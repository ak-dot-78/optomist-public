package com.optomist.backend_app.dto;

import java.math.BigDecimal;

public record AnnualReturnResponse(BigDecimal annualGainValue, BigDecimal annualGainPercent) {
}

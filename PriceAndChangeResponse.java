package com.optomist.backend_app.dto;

import java.math.BigDecimal;

public record PriceAndChangeResponse(
    BigDecimal livePrice,
    BigDecimal percentageChange
) {}
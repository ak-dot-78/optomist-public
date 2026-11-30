package com.optomist.backend_app.dto.market_data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Candle(
    LocalDate date,
    BigDecimal open, 
    BigDecimal high,
    BigDecimal low,
    BigDecimal close, 
    BigDecimal adjclose,
    Long volume,
    boolean synthetic
) {}

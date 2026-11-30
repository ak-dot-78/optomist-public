package com.optomist.backend_app.dto.market_data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SymbolData(
    String symbol,
    String name,
    String type,
    String exchange,
    String currency,
    Boolean active,
    Coverage coverage
) {}

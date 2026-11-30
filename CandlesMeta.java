package com.optomist.backend_app.dto.market_data;

public record CandlesMeta(
    String asOf,
    String disclaimer,
    String symbol,
    String source
) {}

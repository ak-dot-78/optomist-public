package com.optomist.backend_app.dto.market_data;

public record BatchQuoteItem(
    String symbol,
    String source,
    Boolean stale,
    Quote quote,
    ApiError error
) {}

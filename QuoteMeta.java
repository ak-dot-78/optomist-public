package com.optomist.backend_app.dto.market_data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record QuoteMeta(
    String symbol,
    String source,
    String asOf,
    String disclaimer,
    Boolean stale,
    String spreadSource) {}


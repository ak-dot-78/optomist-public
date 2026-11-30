package com.optomist.backend_app.dto.market_data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CandlesResponse(
    CandlesData data,
    CandlesMeta meta
) {}

package com.optomist.backend_app.dto.analytics;

import java.util.List;

public record TickerAnalyticsResponse(
    List<TickerAnalyticsRow> rows,
    long total
) {}

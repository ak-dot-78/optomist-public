package com.optomist.backend_app.dto.analytics;

import java.util.List;

public record PieAnalyticsResponse(
    String measure,
    String breakdown,
    List<PieAnalyticsSlice> slices
) {}

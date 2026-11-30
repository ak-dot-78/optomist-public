package com.optomist.backend_app.dto.analytics;

import java.util.List;

public record LineAnalyticsResponse(
    String measure,
    String bucket,
    List<LineAnalyticsPoint> points
) {}

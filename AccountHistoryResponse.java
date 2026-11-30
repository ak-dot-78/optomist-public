package com.optomist.backend_app.dto;

import java.util.List;

public record AccountHistoryResponse(
    String market,
    String range,
    String seriesLabel,
    List<AccountHistoryPointResponse> points
) {}
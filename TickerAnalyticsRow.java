package com.optomist.backend_app.dto.analytics;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TickerAnalyticsRow(
    String ticker,
    String name,
    String market,
    String type,
    String action,
    String status,
    Long orders,
    BigDecimal tradeValue,
    BigDecimal quantity,
    Long activeClients,
    LocalDateTime lastTradedAt
) {}

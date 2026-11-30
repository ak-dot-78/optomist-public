package com.optomist.backend_app.dto;

import java.math.BigDecimal;
import java.util.List;

import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;

public record DashboardOverviewResponse(
        String name,
        BigDecimal portfolioValue,
        BigDecimal costBasis,
        BigDecimal gainValue,
        BigDecimal gainPercent,
        BigDecimal todayChangeValue,
        BigDecimal todayChangePercent,
        BigDecimal contributedThisYear,
        List<DashboardHoldingResponse> holdings) {

    public record DashboardHoldingResponse(
            String symbol,
            String name,
            Market market,
            InstrumentType type,
            BigDecimal shares,
            BigDecimal livePrice,
            BigDecimal marketValue,
            BigDecimal costBasis,
            BigDecimal todayChangePercent) {
    }
}

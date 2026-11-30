package com.optomist.backend_app.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.optomist.backend_app.dto.analytics.TickerAnalyticsResponse;
import com.optomist.backend_app.dto.analytics.LineAnalyticsResponse;
import com.optomist.backend_app.dto.analytics.PieAnalyticsResponse;
import com.optomist.backend_app.service.AnalyticsService;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/tickers")
    public ResponseEntity<TickerAnalyticsResponse> getTickerAnalytics(
        @RequestParam(defaultValue = "30") int timeFrameDays,
        @RequestParam(defaultValue = "ALL") String activity,
        @RequestParam(defaultValue = "ALL") String instrumentType,
        @RequestParam(defaultValue = "ALL") String market,
        @RequestParam(defaultValue = "ALL") String status
    ) {
        return ResponseEntity.ok(analyticsService.getTickerAnalytics(
            timeFrameDays, activity, instrumentType, market, status
        ));
    }

    @GetMapping("/line")
    public ResponseEntity<LineAnalyticsResponse> getLineAnalytics(
        @RequestParam(defaultValue = "30") int timeFrameDays,
        @RequestParam(defaultValue = "NUMBER_OF_TRADES") String measure,
        @RequestParam(defaultValue = "ALL") String instrumentType,
        @RequestParam(defaultValue = "ALL") String market
    ) {
        return ResponseEntity.ok(analyticsService.getLineAnalytics(
            timeFrameDays, measure, instrumentType, market
        ));
    }

    @GetMapping("/pie")
    public ResponseEntity<PieAnalyticsResponse> getPieAnalytics(
        @RequestParam(defaultValue = "30") int timeFrameDays,
        @RequestParam(defaultValue = "NUMBER_OF_TRADES") String measure,
        @RequestParam(defaultValue = "INSTRUMENT_TYPE") String breakdown,
        @RequestParam(defaultValue = "ALL") String instrumentType,
        @RequestParam(defaultValue = "ALL") String market
    ) {
        return ResponseEntity.ok(analyticsService.getPieAnalytics(
            timeFrameDays, measure, breakdown, instrumentType, market
        ));
    }
}

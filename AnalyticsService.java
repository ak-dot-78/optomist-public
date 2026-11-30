package com.optomist.backend_app.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.optomist.backend_app.dto.analytics.TickerAnalyticsResponse;
import com.optomist.backend_app.dto.analytics.TickerAnalyticsRow;
import com.optomist.backend_app.dto.analytics.LineAnalyticsPoint;
import com.optomist.backend_app.dto.analytics.LineAnalyticsResponse;
import com.optomist.backend_app.dto.analytics.PieAnalyticsResponse;
import com.optomist.backend_app.dto.analytics.PieAnalyticsSlice;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.repository.AnalyticsRepository;

@Service
public class AnalyticsService {

    private static final Set<String> VALID_STATUSES = Set.of(
        "SUCCESSFUL", "PROCESSING", "PENDING", "VALIDATED", "REJECTED"
    );
    private static final Set<String> VALID_INSTRUMENT_TYPES = Set.of(
        "EQUITY", "ETF", "FX", "CRYPTO", "CASH"
    );
    private static final Set<String> VALID_MARKETS = Set.of("US", "IN", "FX", "CRYPTO");
    private static final Set<String> VALID_ACTIONS = Arrays.stream(Action.values())
        .map(Enum::name)
        .collect(Collectors.toUnmodifiableSet());
    private static final Set<String> VALID_LINE_MEASURES = Set.of("NUMBER_OF_TRADES", "ACTIVE_CLIENTS");
    private static final Set<String> VALID_PIE_BREAKDOWNS = Set.of("INSTRUMENT_TYPE", "MARKET", "ACTION");
    private static final DateTimeFormatter DAY_LABEL_FORMATTER =
        DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_LABEL_FORMATTER =
        DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final AnalyticsRepository analyticsRepository;

    public AnalyticsService(AnalyticsRepository analyticsRepository) {
        this.analyticsRepository = analyticsRepository;
    }

    public TickerAnalyticsResponse getTickerAnalytics(
        int timeFrameDays,
        String activity,
        String instrumentType,
        String market,
        String status
    ) {
        if (timeFrameDays < 1 || timeFrameDays > 3650) {
            throw badRequest("timeFrameDays must be between 1 and 3650");
        }

        String normalizedActivity = normalizeOptional(activity, "activity");
        validateValue(normalizedActivity, VALID_ACTIONS, "activity");

        String normalizedInstrumentType = normalizeOptional(instrumentType, "instrumentType");
        validateValue(normalizedInstrumentType, VALID_INSTRUMENT_TYPES, "instrumentType");

        String normalizedMarket = normalizeOptional(market, "market");
        validateValue(normalizedMarket, VALID_MARKETS, "market");

        String normalizedStatus = normalizeOptional(status, "status");
        validateValue(normalizedStatus, VALID_STATUSES, "status");

        List<TickerAnalyticsRow> rows = analyticsRepository.findTickerAnalytics(
            LocalDateTime.now().minusDays(timeFrameDays),
            normalizedStatus,
            normalizedInstrumentType,
            normalizedMarket,
            normalizedActivity
        ).stream().map(row -> new TickerAnalyticsRow(
            row.getTicker(),
            row.getName(),
            row.getMarket(),
            row.getType(),
            row.getAction(),
            row.getStatus(),
            row.getOrders(),
            row.getTradeValue(),
            row.getQuantity(),
            row.getActiveClients(),
            row.getLastTradedAt()
        )).toList();

        return new TickerAnalyticsResponse(rows, rows.size());
    }

    public LineAnalyticsResponse getLineAnalytics(
        int timeFrameDays,
        String measure,
        String instrumentType,
        String market
    ) {
        validateTimeFrame(timeFrameDays);

        String normalizedMeasure = normalizeRequired(measure, "measure");
        validateValue(normalizedMeasure, VALID_LINE_MEASURES, "measure");

        String normalizedInstrumentType = normalizeOptional(instrumentType, "instrumentType");
        validateValue(normalizedInstrumentType, VALID_INSTRUMENT_TYPES, "instrumentType");

        String normalizedMarket = normalizeOptional(market, "market");
        validateValue(normalizedMarket, VALID_MARKETS, "market");

        LocalDateTime toAt = LocalDateTime.now();
        LocalDateTime fromAt = toAt.minusDays(timeFrameDays);
        String bucket = lineBucket(timeFrameDays);

        List<LineAnalyticsPoint> points = analyticsRepository.findLineAnalytics(
            fromAt,
            toAt,
            bucket,
            normalizedMeasure,
            normalizedInstrumentType,
            normalizedMarket
        ).stream().map(point -> new LineAnalyticsPoint(
            formatLineLabel(point.getBucket(), bucket),
            point.getValue()
        )).toList();

        return new LineAnalyticsResponse(normalizedMeasure, bucket, points);
    }

    public PieAnalyticsResponse getPieAnalytics(
        int timeFrameDays,
        String measure,
        String breakdown,
        String instrumentType,
        String market
    ) {
        validateTimeFrame(timeFrameDays);

        String normalizedMeasure = normalizeRequired(measure, "measure");
        validateValue(normalizedMeasure, VALID_LINE_MEASURES, "measure");

        String normalizedBreakdown = normalizeRequired(breakdown, "breakdown");
        validateValue(normalizedBreakdown, VALID_PIE_BREAKDOWNS, "breakdown");

        String normalizedInstrumentType = normalizeOptional(instrumentType, "instrumentType");
        validateValue(normalizedInstrumentType, VALID_INSTRUMENT_TYPES, "instrumentType");

        String normalizedMarket = normalizeOptional(market, "market");
        validateValue(normalizedMarket, VALID_MARKETS, "market");

        LocalDateTime toAt = LocalDateTime.now();
        LocalDateTime fromAt = toAt.minusDays(timeFrameDays);

        List<PieAnalyticsSlice> slices = analyticsRepository.findPieAnalytics(
            fromAt,
            toAt,
            normalizedMeasure,
            normalizedBreakdown,
            normalizedInstrumentType,
            normalizedMarket
        ).stream().map(slice -> new PieAnalyticsSlice(
            slice.getLabel(),
            slice.getValue()
        )).toList();

        return new PieAnalyticsResponse(normalizedMeasure, normalizedBreakdown, slices);
    }

    private void validateTimeFrame(int timeFrameDays) {
        if (timeFrameDays < 1 || timeFrameDays > 3650) {
            throw badRequest("timeFrameDays must be between 1 and 3650");
        }
    }

    private String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw badRequest(fieldName + " is required");
        }

        return value.trim().toUpperCase(Locale.ROOT);
    }

    private String lineBucket(int timeFrameDays) {
        return timeFrameDays <= 30 ? "day" : timeFrameDays <= 90 ? "week" : "month";
    }

    private String formatLineLabel(LocalDateTime bucket, String bucketType) {
        return "month".equals(bucketType)
            ? bucket.format(MONTH_LABEL_FORMATTER)
            : bucket.format(DAY_LABEL_FORMATTER);
    }

    private String normalizeOptional(String value, String fieldName) {
        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value)
                || value.toLowerCase(Locale.ROOT).startsWith("all ")) {
            return null;
        }

        return value.trim().toUpperCase(Locale.ROOT);
    }

    private void validateValue(String value, Set<String> validValues, String fieldName) {
        if (value != null && !validValues.contains(value)) {
            throw badRequest("Unsupported " + fieldName + " value: " + value);
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}

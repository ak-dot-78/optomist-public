package com.optomist.backend_app.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface AnalyticsRepository extends Repository<com.optomist.backend_app.model.Order, java.util.UUID> {

    interface TickerAnalyticsProjection {
        String getTicker();
        String getName();
        String getMarket();
        String getType();
        String getAction();
        String getStatus();
        Long getOrders();
        java.math.BigDecimal getTradeValue();
        java.math.BigDecimal getQuantity();
        Long getActiveClients();
        LocalDateTime getLastTradedAt();
    }

    interface LineAnalyticsProjection {
        LocalDateTime getBucket();
        Long getValue();
    }

    interface PieAnalyticsProjection {
        String getLabel();
        Long getValue();
    }

    @Query(value = """
        SELECT
            i.ticker AS ticker,
            i.name AS name,
            CAST(i.market AS text) AS market,
            CAST(i.type AS text) AS type,
            (array_agg(
                o.action::text
                ORDER BY COALESCE(o.traded_at, o.placed_at) DESC
            ))[1] AS action,
            (array_agg(
                CAST(o.status AS text)
                ORDER BY COALESCE(o.traded_at, o.placed_at) DESC
            ))[1] AS status,
            COUNT(o.id) AS orders,
            COALESCE(SUM(COALESCE(o.final_price, o.initial_price) * o.quantity), 0) AS trade_value,
            COALESCE(SUM(o.quantity), 0) AS quantity,
            COUNT(DISTINCT o.user_id) AS active_clients,
            MAX(COALESCE(o.traded_at, o.placed_at)) AS last_traded_at
        FROM orders o
        JOIN instruments i ON i.id = o.instrument_id
        WHERE COALESCE(o.traded_at, o.placed_at) >= :fromAt
          AND (:status IS NULL OR CAST(o.status AS text) = :status)
          AND (:instrumentType IS NULL OR CAST(i.type AS text) = :instrumentType)
          AND (:market IS NULL OR CAST(i.market AS text) = :market)
          AND (:activity IS NULL OR o.action::text = :activity)
        GROUP BY i.ticker, i.name, i.market, i.type
        ORDER BY trade_value DESC, i.ticker
        """, nativeQuery = true)
    List<TickerAnalyticsProjection> findTickerAnalytics(
        @Param("fromAt") LocalDateTime fromAt,
        @Param("status") String status,
        @Param("instrumentType") String instrumentType,
        @Param("market") String market,
        @Param("activity") String activity
    );

    @Query(value = """
        WITH buckets AS (
            SELECT generate_series(
                date_trunc(CAST(:bucket AS text), CAST(:fromAt AS timestamp)),
                date_trunc(CAST(:bucket AS text), CAST(:toAt AS timestamp)),
                CASE CAST(:bucket AS text)
                    WHEN 'day' THEN interval '1 day'
                    WHEN 'week' THEN interval '1 week'
                    ELSE interval '1 month'
                END
            ) AS bucket
        ),
        filtered_orders AS (
            SELECT
                date_trunc(CAST(:bucket AS text), o.traded_at) AS bucket,
                o.id,
                o.user_id
            FROM orders o
            JOIN instruments i ON i.id = o.instrument_id
            WHERE o.status::text = 'SUCCESSFUL'
              AND o.traded_at IS NOT NULL
              AND o.traded_at >= :fromAt
              AND o.traded_at <= :toAt
              AND (:instrumentType IS NULL OR i.type::text = :instrumentType)
              AND (:market IS NULL OR i.market::text = :market)
        ),
        aggregates AS (
            SELECT
                bucket,
                CASE
                    WHEN :measure = 'ACTIVE_CLIENTS' THEN COUNT(DISTINCT user_id)
                    ELSE COUNT(id)
                END AS value
            FROM filtered_orders
            GROUP BY bucket
        )
        SELECT
            b.bucket AS bucket,
            COALESCE(a.value, 0) AS value
        FROM buckets b
        LEFT JOIN aggregates a ON a.bucket = b.bucket
        ORDER BY b.bucket
        """, nativeQuery = true)
    List<LineAnalyticsProjection> findLineAnalytics(
        @Param("fromAt") LocalDateTime fromAt,
        @Param("toAt") LocalDateTime toAt,
        @Param("bucket") String bucket,
        @Param("measure") String measure,
        @Param("instrumentType") String instrumentType,
        @Param("market") String market
    );

    @Query(value = """
        WITH filtered_orders AS (
            SELECT
                CASE CAST(:breakdown AS text)
                    WHEN 'MARKET' THEN i.market::text
                    WHEN 'ACTION' THEN o.action::text
                    ELSE CASE
                        WHEN :instrumentType IS NOT NULL THEN i.ticker
                        ELSE i.type::text
                    END
                END AS label,
                o.id,
                o.user_id
            FROM orders o
            JOIN instruments i ON i.id = o.instrument_id
            WHERE o.status::text = 'SUCCESSFUL'
              AND o.traded_at IS NOT NULL
              AND o.traded_at >= :fromAt
              AND o.traded_at <= :toAt
              AND (:instrumentType IS NULL OR i.type::text = :instrumentType)
              AND (:market IS NULL OR i.market::text = :market)
        )
        SELECT
            label,
            CASE
                WHEN :measure = 'ACTIVE_CLIENTS' THEN COUNT(DISTINCT user_id)
                ELSE COUNT(id)
            END AS value
        FROM filtered_orders
        GROUP BY label
        ORDER BY value DESC, label
        """, nativeQuery = true)
    List<PieAnalyticsProjection> findPieAnalytics(
        @Param("fromAt") LocalDateTime fromAt,
        @Param("toAt") LocalDateTime toAt,
        @Param("measure") String measure,
        @Param("breakdown") String breakdown,
        @Param("instrumentType") String instrumentType,
        @Param("market") String market
    );
}

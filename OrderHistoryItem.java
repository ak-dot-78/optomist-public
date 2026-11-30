package com.optomist.backend_app.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.optomist.backend_app.model.Order;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Currency;
import com.optomist.backend_app.model.enums.Market;
import com.optomist.backend_app.model.enums.OrderStatus;

public record OrderHistoryItem(
        UUID id,
        String instrument,
        String instrumentName,
        String side,
        Action action,
        BigDecimal quantity,
        BigDecimal finalPrice,
        BigDecimal totalCost,
        Currency currency,
        Market market,
        OrderStatus status,
        LocalDateTime scheduledTradeTime,
        BigDecimal limitPrice,
        LocalDateTime placedAt,
        LocalDateTime tradedAt) {

    public static OrderHistoryItem from(Order order) {
        BigDecimal finalPrice = order.getFinalPrice();
        BigDecimal totalCost = finalPrice == null
                ? null
                : finalPrice.multiply(order.getQuantity());
        String side = order.getAction().name().startsWith("SELL") ? "SELL" : "BUY";

        return new OrderHistoryItem(
                order.getId(),
                order.getInstrument().getTicker(),
                order.getInstrument().getName(),
                side,
                order.getAction(),
                order.getQuantity(),
                finalPrice,
                totalCost,
                order.getCurrency(),
                order.getInstrument().getMarket(),
                order.getStatus(),
                order.getScheduledTradeTime(),
                order.getLimitPrice(),
                order.getPlacedAt(),
                order.getTradedAt());
    }
}

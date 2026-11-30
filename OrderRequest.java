package com.optomist.backend_app.dto;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Currency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderRequest(
    @Valid 
    UUID userId,
    @Positive(message = "Initial price must be greater than 0")
    BigDecimal initialPrice,
    @Positive(message = "Limit price must be greater than 0")
    BigDecimal limitPrice,
    @NotNull(message = "Instrument is required")
    InstrumentRequest instrument,
    @Positive(message = "Quantity must be greater than 0")
    BigDecimal quantity,
    LocalDateTime scheduledTradeTime,
    @NotNull(message = "Action is required")
    Action action,
    UUID holdingId,
    Currency currency
) {
    public OrderRequest(
            UUID userId,
            BigDecimal initialPrice,
            BigDecimal limitPrice,
            InstrumentRequest instrument,
            BigDecimal quantity,
            LocalDateTime scheduledTradeTime,
            Action action) {
        this(userId, initialPrice, limitPrice, instrument, quantity, scheduledTradeTime, action, null, null);
    }
}
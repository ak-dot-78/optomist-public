package com.optomist.backend_app.model;

import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GenerationType;
import jakarta.persistence.OneToOne;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.stereotype.Component;
import com.optomist.backend_app.model.enums.Action;
import com.optomist.backend_app.model.enums.Currency;
import java.math.BigDecimal;

import com.optomist.backend_app.model.enums.OrderStatus;

import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import java.util.UUID;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne  
    @JoinColumn(name = "instrument_id")
    private Instrument instrument;

    @Column(precision = 18, scale = 4)
    private BigDecimal initialPrice;
    @Column(precision = 18, scale = 4)
    private BigDecimal finalPrice;
    @Column(precision = 18, scale = 4)
    private BigDecimal limitPrice;
    @Column(precision = 18, scale = 4)
    private BigDecimal quantity;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private Currency currency;
    private LocalDateTime placedAt;
    private LocalDateTime tradedAt;
    private LocalDateTime scheduledTradeTime;
    private UUID holdingId;
    @Column(columnDefinition = "TEXT")
    private String error;
    @Column(columnDefinition = "TEXT")
    private String notes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private OrderStatus status;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private Action action;

    public Order() {
    }

    public Order(User user, BigDecimal initialPrice, BigDecimal finalPrice, BigDecimal quantity, Currency currency, LocalDateTime placedAt, Action action, OrderStatus status, LocalDateTime scheduledTradeTime, BigDecimal limitPrice) {
        // Status determines the time it is traded at
        this.user = user;
        this.initialPrice = initialPrice;
        this.finalPrice = finalPrice;
        this.limitPrice = limitPrice;
        this.quantity = quantity;
        this.currency = currency;
        this.placedAt = placedAt;
        this.scheduledTradeTime = scheduledTradeTime;
        this.action = action;
        this.status = status;
    }

    public UUID getId() {
        return this.id;
    }

    public User getUser() {
        return this.user;
    }

    public void setUser(User userId) {
        this.user = userId;
    }

    public Instrument getInstrument() {
        return this.instrument;
    }

    public void setInstrument(Instrument instrument) {
        this.instrument = instrument;
    }

    public BigDecimal getInitialPrice() {
        return this.initialPrice;
    }

    public BigDecimal getFinalPrice() {
        return this.finalPrice;
    }

    public Currency getCurrency() {
        return this.currency;
    }

    public void setCurrency(Currency currency) {
        this.currency = currency;
    }

    public void setInitialPrice(BigDecimal initialPrice) {
        this.initialPrice = initialPrice;
    }

    public void setFinalPrice(BigDecimal finalPrice) {
        this.finalPrice = finalPrice;
    }
    
    public BigDecimal getLimitPrice() {
        return this.limitPrice;
    }

    public void setLimitPrice(BigDecimal limitPrice) {
        this.limitPrice = limitPrice;
    }

    public BigDecimal getQuantity() {
        return this.quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getPlacedAt() {
        return this.placedAt;
    }

    public LocalDateTime getScheduledTradeTime() {
        return this.scheduledTradeTime;
    }

    public void setScheduledTradeTime(LocalDateTime scheduledTradeTime) {
        this.scheduledTradeTime = scheduledTradeTime;
    }

    public UUID getHoldingId() {
        return this.holdingId;
    }

    public void setHoldingId(UUID holdingId) {
        this.holdingId = holdingId;
    }

    public void setPlacedAt(LocalDateTime placedAt) {
        this.placedAt = placedAt;
    }

    public LocalDateTime getTradedAt() {
        return this.tradedAt;
    }

    public void setTradedAt(LocalDateTime tradedAt) {
        this.tradedAt = tradedAt;
    }

    public String getError() {
        return this.error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getNotes() {
        return this.notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public OrderStatus getStatus() {
        return this.status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Action getAction() {
        return this.action;
    }

    public void setAction(Action action) {
        this.action = action;
    }
}

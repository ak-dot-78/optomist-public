package com.optomist.backend_app.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;

import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "instruments")
public class Instrument {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id")
    private UUID id;

    private String name;
    private String ticker;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private Market market;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    private InstrumentType type;

    // Default constructor for JPA/Hibernate
    public Instrument() {
    }

    public UUID getId() {
        return this.id;
    }

    public Instrument(String ticker, InstrumentType type, Market market, String name) {
        this.ticker = ticker;
        this.type = type;
        this.market = market;
        this.name = name;
    }

    public String getTicker() {
        return this.ticker;
    }

    public InstrumentType getType() {
        return this.type;

    }

    public Market getMarket() {
        return this.market;
    }

    public InstrumentType getInstrumentType() {
        return this.type;
    }

    public BigDecimal getLivePrice() {
        // implement after getting API
        return BigDecimal.valueOf(100);
    }

    public String getName() {
        return this.name;
    }

}

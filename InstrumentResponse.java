package com.optomist.backend_app.dto;

import java.util.UUID;

import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;

public record InstrumentResponse(
    UUID id,
    String ticker,
    String name,
    Market market,
    InstrumentType type
) {}
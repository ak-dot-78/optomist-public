package com.optomist.backend_app.dto;

import com.optomist.backend_app.model.enums.InstrumentType;
import com.optomist.backend_app.model.enums.Market;

public record InstrumentRequest(
    String ticker,
    InstrumentType type,
    Market market,
    String name
) {}

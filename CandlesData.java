package com.optomist.backend_app.dto.market_data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CandlesData(
    String symbol, 
    String interval, 
    String currency, 
    List<Candle> candles
) {}

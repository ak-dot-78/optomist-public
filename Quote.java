package com.optomist.backend_app.dto.market_data;

import java.math.BigDecimal;
import java.time.Instant;

public record Quote(
    String symbol, 
    BigDecimal price, 
    BigDecimal bid, 
    BigDecimal ask,  
    BigDecimal spreadBps, 
    String currency, 
    BigDecimal change,   
    BigDecimal changePercent,
    BigDecimal previousClose,
    Instant asOf,
    String marketState) {}

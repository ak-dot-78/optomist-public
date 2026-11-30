package com.optomist.backend_app.dto.market_data;

import java.util.Map;

public record ApiError(
    String code, 
    String message, 
    Map<String, Object> details
) {}

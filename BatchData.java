package com.optomist.backend_app.dto.market_data;

import java.util.List;

public record BatchData(
    List<BatchQuoteItem> quotes
) {}

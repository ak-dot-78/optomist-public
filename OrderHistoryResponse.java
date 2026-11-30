package com.optomist.backend_app.dto;

import java.util.List;

public record OrderHistoryResponse(
        List<OrderHistoryItem> orders,
        int page,
        int size,
        long totalElements,
        int totalPages) {
}

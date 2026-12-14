package com.impronics.orderflow;

public record OrderResponse(
        String orderId,
        String status,
        long responseTimeMs,
        String message
) {
}
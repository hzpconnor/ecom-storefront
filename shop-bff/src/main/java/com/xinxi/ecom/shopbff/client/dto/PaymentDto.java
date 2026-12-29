package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Payment of payment-service.
 */
public record PaymentDto(UUID paymentId, UUID orderId, UUID userId, long amountCents, String currency, String method,
        String status, int attemptNo, String cashierPath, Instant expiresAt, Instant completedAt, Instant createdAt) {
}

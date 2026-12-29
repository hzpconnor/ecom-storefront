package com.xinxi.ecom.shopbff.view;

import java.time.Instant;
import java.util.UUID;

/**
 * Payment of the storefront: the payment of payment-service plus the absolute URL of the simulated
 * cashier page.
 */
public record PaymentView(UUID paymentId, UUID orderId, UUID userId, long amountCents, String currency, String method,
        String status, int attemptNo, String cashierPath, Instant expiresAt, Instant completedAt, Instant createdAt,
        String cashierUrl) {
}

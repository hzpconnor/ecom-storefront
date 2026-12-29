package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Order summary of a listing page of order-service.
 */
public record OrderSummaryDto(UUID orderId, String orderNo, UUID userId, String status, List<OrderItemDto> items,
        long itemsTotalCents, long promotionDiscountCents, long couponDiscountCents, long discountTotalCents,
        long payableCents, String currency, String couponCode, Instant expiresAt, Instant createdAt) {
}

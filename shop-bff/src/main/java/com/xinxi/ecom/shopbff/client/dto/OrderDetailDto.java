package com.xinxi.ecom.shopbff.client.dto;

import com.xinxi.ecom.commons.model.Address;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Order detail of order-service.
 */
public record OrderDetailDto(UUID orderId, String orderNo, UUID userId, String status, List<OrderItemDto> items,
        long itemsTotalCents, long promotionDiscountCents, long couponDiscountCents, long discountTotalCents,
        long payableCents, String currency, String couponCode, Instant expiresAt, Instant createdAt, UUID paymentId,
        Address shippingAddress, String remark, String cancelReason, Instant paidAt, Instant shippedAt,
        Instant completedAt, Instant cancelledAt, Instant refundedAt, Instant updatedAt,
        List<OrderStatusHistoryDto> statusHistory) {
}

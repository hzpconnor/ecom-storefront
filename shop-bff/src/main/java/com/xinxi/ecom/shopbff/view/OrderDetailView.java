package com.xinxi.ecom.shopbff.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.xinxi.ecom.commons.model.Address;
import com.xinxi.ecom.shopbff.client.dto.OrderItemDto;
import com.xinxi.ecom.shopbff.client.dto.OrderStatusHistoryDto;
import com.xinxi.ecom.shopbff.client.dto.PaymentDto;
import com.xinxi.ecom.shopbff.client.dto.ShipmentDto;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Order detail of the storefront: the order of order-service with its payment and shipment.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record OrderDetailView(UUID orderId, String orderNo, UUID userId, String status, List<OrderItemDto> items,
        long itemsTotalCents, long promotionDiscountCents, long couponDiscountCents, long discountTotalCents,
        long payableCents, String currency, String couponCode, Instant expiresAt, Instant createdAt, UUID paymentId,
        Address shippingAddress, String remark, String cancelReason, Instant paidAt, Instant shippedAt,
        Instant completedAt, Instant cancelledAt, Instant refundedAt, Instant updatedAt,
        List<OrderStatusHistoryDto> statusHistory, PaymentDto payment, ShipmentDto shipment) {
}

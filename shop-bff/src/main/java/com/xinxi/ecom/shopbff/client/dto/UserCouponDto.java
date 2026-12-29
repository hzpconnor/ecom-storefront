package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Coupon of a user.
 */
public record UserCouponDto(UUID id, UUID templateId, String code, String name, String type, Long thresholdCents,
        Long discountCents, Integer discountPercent, UUID userId, String status, UUID orderId, Instant claimedAt,
        Instant reservedAt, Instant usedAt, Instant expiresAt) {
}

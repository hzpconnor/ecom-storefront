package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Promotion applied by a discount calculation.
 */
public record AppliedPromotion(UUID promotionId, String name, String type, long discountCents) {
}

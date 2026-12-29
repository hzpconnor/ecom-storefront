package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Result of a discount calculation of promotion-service.
 */
public record CalculationResult(List<CalculatedLine> items, long subtotalCents, long promotionDiscountCents,
        long couponDiscountCents, long discountTotalCents, long payableCents, String currency,
        AppliedPromotion appliedPromotion, AppliedCoupon appliedCoupon) {
}

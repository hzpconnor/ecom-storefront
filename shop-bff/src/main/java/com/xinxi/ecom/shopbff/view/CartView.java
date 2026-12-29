package com.xinxi.ecom.shopbff.view;

import com.xinxi.ecom.shopbff.client.dto.AppliedCoupon;
import com.xinxi.ecom.shopbff.client.dto.AppliedPromotion;
import java.util.List;

/**
 * Cart of the storefront: cart-service lines enriched with product, price, stock and discounts.
 */
public record CartView(List<CartLineView> items, int itemCount, long subtotalCents, long promotionDiscountCents,
        long couponDiscountCents, long discountTotalCents, long payableCents, String currency,
        AppliedPromotion appliedPromotion, AppliedCoupon appliedCoupon) {

    public static CartView empty(String currency) {
        return new CartView(List.of(), 0, 0L, 0L, 0L, 0L, 0L, currency, null, null);
    }
}

package com.xinxi.ecom.shopbff.client.dto;

/**
 * Coupon applied by a discount calculation.
 */
public record AppliedCoupon(String code, long discountCents) {
}

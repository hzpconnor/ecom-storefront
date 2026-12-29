package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Claim coupon request of promotion-service.
 */
public record ClaimCouponRequest(@NotBlank @Size(min = 1, max = 32) String code) {
}

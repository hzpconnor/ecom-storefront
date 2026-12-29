package com.xinxi.ecom.shopbff.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code POST /api/shop/payments/{paymentId}/simulate}. The value is parsed by the
 * controller so that an unknown outcome is answered with {@code VALIDATION_ERROR}.
 */
public record SimulatePaymentBody(@NotBlank String outcome) {
}

package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Create payment request of payment-service.
 */
public record CreatePaymentRequest(UUID orderId) {
}

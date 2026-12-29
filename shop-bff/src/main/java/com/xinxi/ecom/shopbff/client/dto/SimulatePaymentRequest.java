package com.xinxi.ecom.shopbff.client.dto;

/**
 * Simulate payment request of payment-service.
 */
public record SimulatePaymentRequest(PaymentOutcome outcome, String reason) {
}

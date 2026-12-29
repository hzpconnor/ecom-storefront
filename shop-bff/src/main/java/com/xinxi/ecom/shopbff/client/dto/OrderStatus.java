package com.xinxi.ecom.shopbff.client.dto;

/**
 * Status of an order, see domain.md.
 */
public enum OrderStatus {
    PENDING,
    AWAITING_PAYMENT,
    PAID,
    SHIPPED,
    COMPLETED,
    CANCELLED,
    REFUNDING,
    REFUNDED
}

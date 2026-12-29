package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;

/**
 * Entry of the status history of an order.
 */
public record OrderStatusHistoryDto(String fromStatus, String toStatus, String reason, Instant createdAt) {
}

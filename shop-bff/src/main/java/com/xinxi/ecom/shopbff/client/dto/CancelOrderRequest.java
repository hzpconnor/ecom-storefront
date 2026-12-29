package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.Size;

/**
 * Cancel order request of order-service.
 */
public record CancelOrderRequest(@Size(max = 200) String reason) {
}

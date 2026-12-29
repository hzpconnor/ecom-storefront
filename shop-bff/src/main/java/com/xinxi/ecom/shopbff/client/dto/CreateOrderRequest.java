package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;
import java.util.UUID;

/**
 * Create order request of order-service.
 */
public record CreateOrderRequest(List<CreateOrderItem> items, UUID addressId, String couponCode, String remark) {
}

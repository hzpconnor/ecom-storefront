package com.xinxi.ecom.shopbff.client.dto;

import java.util.Map;
import java.util.UUID;

/**
 * Line of an order.
 */
public record OrderItemDto(UUID skuId, UUID productId, String productTitle, String skuCode, Map<String, String> specs,
        String imageUrl, long unitPriceCents, int quantity, long lineDiscountCents, long linePayableCents) {
}

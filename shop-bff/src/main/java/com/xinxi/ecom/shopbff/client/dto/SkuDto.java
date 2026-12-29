package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * SKU of a product detail.
 */
public record SkuDto(UUID skuId, UUID productId, String skuCode, Map<String, String> specs, String status,
        Instant createdAt, Instant updatedAt) {
}

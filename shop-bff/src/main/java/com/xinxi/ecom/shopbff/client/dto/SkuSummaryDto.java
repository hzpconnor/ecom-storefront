package com.xinxi.ecom.shopbff.client.dto;

import java.util.Map;
import java.util.UUID;

/**
 * SKU snapshot of product-service, used to enrich the cart.
 */
public record SkuSummaryDto(UUID skuId, UUID productId, String productTitle, String skuCode, Map<String, String> specs,
        String imageUrl, String productStatus, String skuStatus) {
}

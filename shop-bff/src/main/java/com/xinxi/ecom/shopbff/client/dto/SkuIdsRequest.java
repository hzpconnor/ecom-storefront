package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;
import java.util.UUID;

/**
 * Batch request of SKU identifiers, used by the batch endpoints of product-service, pricing-service
 * and inventory-service.
 */
public record SkuIdsRequest(List<UUID> skuIds) {
}

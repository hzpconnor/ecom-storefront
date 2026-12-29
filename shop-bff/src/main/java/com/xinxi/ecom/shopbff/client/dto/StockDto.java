package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Stock of a SKU.
 */
public record StockDto(UUID skuId, int availableQty, int reservedQty, boolean inStock, Instant updatedAt) {
}

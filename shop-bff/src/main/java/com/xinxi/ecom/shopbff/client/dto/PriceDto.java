package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Current price of a SKU.
 */
public record PriceDto(UUID skuId, long priceCents, String currency, Instant updatedAt) {
}

package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Line of a discount calculation.
 */
public record CalculationLine(UUID skuId, UUID categoryId, int quantity, long unitPriceCents) {
}

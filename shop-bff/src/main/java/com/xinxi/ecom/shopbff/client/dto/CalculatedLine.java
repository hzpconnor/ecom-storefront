package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Calculated line of a discount calculation.
 */
public record CalculatedLine(UUID skuId, int quantity, long unitPriceCents, long lineTotalCents,
        long lineDiscountCents, long linePayableCents) {
}

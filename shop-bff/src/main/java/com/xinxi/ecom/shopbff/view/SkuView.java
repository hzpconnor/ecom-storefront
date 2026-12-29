package com.xinxi.ecom.shopbff.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import java.util.UUID;

/**
 * SKU of a product detail with its price and stock.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record SkuView(UUID skuId, String skuCode, Map<String, String> specs, String status, Long priceCents,
        String currency, int availableQty, boolean inStock) {
}

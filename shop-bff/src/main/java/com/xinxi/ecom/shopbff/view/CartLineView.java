package com.xinxi.ecom.shopbff.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import java.util.UUID;

/**
 * Line of the enriched cart.
 */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record CartLineView(UUID skuId, int quantity, UUID productId, String productTitle, String skuCode,
        Map<String, String> specs, String imageUrl, Long unitPriceCents, long lineTotalCents, long lineDiscountCents,
        long linePayableCents, int availableQty, boolean inStock, boolean purchasable) {
}

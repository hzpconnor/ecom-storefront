package com.xinxi.ecom.shopbff.view;

import java.util.UUID;

/**
 * Product card of a listing, enriched with the price range of its SKUs.
 */
public record ProductCard(UUID productId, String title, String subtitle, UUID categoryId, String categoryName,
        String mainImageUrl, long minPriceCents, long maxPriceCents, String currency) {
}

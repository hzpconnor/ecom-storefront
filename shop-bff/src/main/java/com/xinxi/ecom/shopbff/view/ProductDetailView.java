package com.xinxi.ecom.shopbff.view;

import com.xinxi.ecom.shopbff.client.dto.ProductImageDto;
import java.util.List;
import java.util.UUID;

/**
 * Product detail of the storefront with price and stock per SKU.
 */
public record ProductDetailView(UUID productId, String title, String subtitle, String description, UUID categoryId,
        String categoryName, List<ProductImageDto> images, List<SkuView> skus, Long minPriceCents, Long maxPriceCents,
        String currency) {
}

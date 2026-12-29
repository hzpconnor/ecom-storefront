package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Product detail of product-service.
 */
public record ProductDetailDto(UUID productId, String title, String subtitle, String description, UUID categoryId,
        String categoryName, String status, List<ProductImageDto> images, List<SkuDto> skus, Instant createdAt,
        Instant updatedAt) {
}

package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Product image with the public URLs of its variants.
 */
public record ProductImageDto(UUID imageId, UUID productId, UUID skuId, String role, String url, String thumbnailUrl,
        String originalUrl, String contentType, Integer width, Integer height, Long sizeBytes, Integer sortOrder) {
}

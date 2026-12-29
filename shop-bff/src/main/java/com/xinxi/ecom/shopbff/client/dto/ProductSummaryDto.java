package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Product summary of a listing page of product-service.
 */
public record ProductSummaryDto(UUID productId, String title, String subtitle, UUID categoryId, String categoryName,
        String mainImageUrl, String status, Instant createdAt) {
}

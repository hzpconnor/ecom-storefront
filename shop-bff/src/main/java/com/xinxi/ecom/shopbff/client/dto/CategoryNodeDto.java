package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;
import java.util.UUID;

/**
 * Category node of the category tree of product-service.
 */
public record CategoryNodeDto(UUID id, String name, String slug, int sortOrder, List<CategoryNodeDto> children) {
}

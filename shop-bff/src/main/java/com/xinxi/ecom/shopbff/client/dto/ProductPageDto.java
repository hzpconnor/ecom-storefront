package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Page of product summaries.
 */
public record ProductPageDto(List<ProductSummaryDto> items, int page, int size, long totalElements, int totalPages) {
}

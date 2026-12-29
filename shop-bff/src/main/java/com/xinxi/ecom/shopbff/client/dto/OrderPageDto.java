package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Page of order summaries.
 */
public record OrderPageDto(List<OrderSummaryDto> items, int page, int size, long totalElements, int totalPages) {
}

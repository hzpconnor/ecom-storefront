package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Discount calculation request of promotion-service.
 */
public record CalculationRequest(List<CalculationLine> items, String couponCode) {
}

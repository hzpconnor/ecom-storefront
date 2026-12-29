package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.List;

/**
 * Cart of cart-service: identifiers and quantities only, prices and stock are added by the BFF.
 */
public record CartDto(List<CartItemDto> items, int itemCount, Instant updatedAt) {
}

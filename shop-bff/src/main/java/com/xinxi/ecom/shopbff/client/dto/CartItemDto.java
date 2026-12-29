package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Line of the cart of cart-service.
 */
public record CartItemDto(UUID skuId, int quantity, Instant addedAt) {
}

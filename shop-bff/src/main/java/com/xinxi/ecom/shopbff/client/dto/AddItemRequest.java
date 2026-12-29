package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * Adds a SKU to the cart or increases its quantity.
 */
public record AddItemRequest(
        @NotNull UUID skuId,
        @Min(1) @Max(99) int quantity) {
}

package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Sets the absolute quantity of a SKU in the cart.
 */
public record UpdateItemRequest(@Min(1) @Max(99) int quantity) {
}

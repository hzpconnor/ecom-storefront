package com.xinxi.ecom.shopbff.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Body of {@code POST /api/shop/orders}. The lines come from the cart of the session.
 */
public record CreateShopOrderRequest(
        @NotNull UUID addressId,
        @Size(max = 32) String couponCode,
        @Size(max = 200) String remark) {
}

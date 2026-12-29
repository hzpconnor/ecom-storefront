package com.xinxi.ecom.shopbff.view;

import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import java.util.List;
import java.util.UUID;

/**
 * Checkout page: cart with totals, saved addresses and usable coupons.
 */
public record CheckoutView(CartView cart, List<AddressDto> addresses, UUID defaultAddressId,
        List<UserCouponDto> coupons) {
}

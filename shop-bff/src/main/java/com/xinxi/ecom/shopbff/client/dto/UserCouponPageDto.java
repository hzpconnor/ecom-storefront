package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Page of user coupons.
 */
public record UserCouponPageDto(List<UserCouponDto> items, int page, int size, long totalElements, int totalPages) {
}

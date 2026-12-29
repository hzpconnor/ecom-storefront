package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.CalculationRequest;
import com.xinxi.ecom.shopbff.client.dto.CalculationResult;
import com.xinxi.ecom.shopbff.client.dto.ClaimCouponRequest;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponPageDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Promotion and coupon endpoints of promotion-service.
 */
@FeignClient(name = "promotion-service", url = "${ecom.clients.promotion-service.url}")
public interface PromotionClient {

    @PostMapping("/api/v1/promotions/calculate")
    CalculationResult calculate(@RequestBody CalculationRequest request);

    @PostMapping("/api/v1/promotions/coupons/claim")
    UserCouponDto claimCoupon(@RequestBody ClaimCouponRequest request);

    @GetMapping("/api/v1/users/me/coupons")
    UserCouponPageDto listMyCoupons(@RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam(value = "status", required = false) String status);
}

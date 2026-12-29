package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.ClaimCouponRequest;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Coupon claiming of the signed in customer.
 */
@RestController
@RequestMapping("/coupons")
public class CouponController {

    private final AccountService accountService;

    public CouponController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/claim")
    @ResponseStatus(HttpStatus.CREATED)
    public UserCouponDto claim(@Valid @RequestBody ClaimCouponRequest request) {
        return accountService.claimCoupon(request);
    }
}

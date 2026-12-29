package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.AddressRequest;
import com.xinxi.ecom.shopbff.client.dto.UpdateProfileRequest;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.client.dto.UserProfileDto;
import com.xinxi.ecom.shopbff.service.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profile, addresses and coupons of the signed in customer.
 */
@RestController
@RequestMapping("/account")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/profile")
    public UserProfileDto profile() {
        return accountService.profile();
    }

    @PutMapping("/profile")
    public UserProfileDto updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return accountService.updateProfile(request);
    }

    @GetMapping("/addresses")
    public List<AddressDto> addresses() {
        return accountService.addresses();
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressDto createAddress(@Valid @RequestBody AddressRequest request) {
        return accountService.createAddress(request);
    }

    @PutMapping("/addresses/{addressId}")
    public AddressDto updateAddress(@PathVariable("addressId") UUID addressId,
            @Valid @RequestBody AddressRequest request) {
        return accountService.updateAddress(addressId, request);
    }

    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@PathVariable("addressId") UUID addressId) {
        accountService.deleteAddress(addressId);
    }

    @PostMapping("/addresses/{addressId}/default")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setDefaultAddress(@PathVariable("addressId") UUID addressId) {
        accountService.setDefaultAddress(addressId);
    }

    @GetMapping("/coupons")
    public List<UserCouponDto> coupons(@RequestParam(name = "status", required = false) String status) {
        CouponStatus couponStatus = RequestValidation.enumValue(CouponStatus.class, status, "status");
        return accountService.coupons(couponStatus == null ? null : couponStatus.name());
    }

    /** Status of a user coupon, see domain.md. */
    public enum CouponStatus {
        AVAILABLE,
        RESERVED,
        REDEEMED,
        RELEASED,
        EXPIRED
    }
}

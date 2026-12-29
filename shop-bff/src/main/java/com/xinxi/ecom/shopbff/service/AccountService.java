package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.client.PromotionClient;
import com.xinxi.ecom.shopbff.client.UserClient;
import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.AddressRequest;
import com.xinxi.ecom.shopbff.client.dto.ClaimCouponRequest;
import com.xinxi.ecom.shopbff.client.dto.RegisterRequest;
import com.xinxi.ecom.shopbff.client.dto.UpdateProfileRequest;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponPageDto;
import com.xinxi.ecom.shopbff.client.dto.UserProfileDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Account of the signed in customer: profile, addresses and coupons.
 */
@Service
public class AccountService {

    /** Upper bound of the coupon list; the BFF answers with a plain array. */
    public static final int COUPON_PAGE_SIZE = 100;

    private final UserClient userClient;
    private final PromotionClient promotionClient;
    private final Downstream downstream;

    public AccountService(UserClient userClient, PromotionClient promotionClient, Downstream downstream) {
        this.userClient = userClient;
        this.promotionClient = promotionClient;
        this.downstream = downstream;
    }

    public UserProfileDto register(RegisterRequest request) {
        return downstream.call(DownstreamClients.USER, () -> userClient.register(request));
    }

    public UserProfileDto profile() {
        return downstream.call(DownstreamClients.USER, userClient::getMyProfile);
    }

    public UserProfileDto updateProfile(UpdateProfileRequest request) {
        return downstream.call(DownstreamClients.USER, () -> userClient.updateMyProfile(request));
    }

    public List<AddressDto> addresses() {
        List<AddressDto> addresses = downstream.call(DownstreamClients.USER, userClient::listMyAddresses);
        return addresses == null ? List.of() : addresses;
    }

    public AddressDto createAddress(AddressRequest request) {
        return downstream.call(DownstreamClients.USER, () -> userClient.createAddress(request));
    }

    public AddressDto updateAddress(UUID addressId, AddressRequest request) {
        return downstream.call(DownstreamClients.USER, () -> userClient.updateAddress(addressId, request));
    }

    public void deleteAddress(UUID addressId) {
        downstream.call(DownstreamClients.USER, () -> {
            userClient.deleteAddress(addressId);
            return null;
        });
    }

    public void setDefaultAddress(UUID addressId) {
        downstream.call(DownstreamClients.USER, () -> {
            userClient.setDefaultAddress(addressId);
            return null;
        });
    }

    public List<UserCouponDto> coupons(String status) {
        UserCouponPageDto page = downstream.call(DownstreamClients.PROMOTION,
                () -> promotionClient.listMyCoupons(0, COUPON_PAGE_SIZE, status));
        return page == null || page.items() == null ? List.of() : page.items();
    }

    public UserCouponDto claimCoupon(ClaimCouponRequest request) {
        return downstream.call(DownstreamClients.PROMOTION, () -> promotionClient.claimCoupon(request));
    }
}

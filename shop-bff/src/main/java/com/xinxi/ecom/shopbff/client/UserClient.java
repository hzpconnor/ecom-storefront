package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.AddressRequest;
import com.xinxi.ecom.shopbff.client.dto.RegisterRequest;
import com.xinxi.ecom.shopbff.client.dto.UpdateProfileRequest;
import com.xinxi.ecom.shopbff.client.dto.UserProfileDto;
import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Profile and address endpoints of user-service.
 */
@FeignClient(name = "user-service", url = "${ecom.clients.user-service.url}")
public interface UserClient {

    @PostMapping("/api/v1/users")
    UserProfileDto register(@RequestBody RegisterRequest request);

    @GetMapping("/api/v1/users/me")
    UserProfileDto getMyProfile();

    @PutMapping("/api/v1/users/me")
    UserProfileDto updateMyProfile(@RequestBody UpdateProfileRequest request);

    @GetMapping("/api/v1/users/me/addresses")
    List<AddressDto> listMyAddresses();

    @PostMapping("/api/v1/users/me/addresses")
    AddressDto createAddress(@RequestBody AddressRequest request);

    @PutMapping("/api/v1/users/me/addresses/{addressId}")
    AddressDto updateAddress(@PathVariable("addressId") UUID addressId, @RequestBody AddressRequest request);

    @DeleteMapping("/api/v1/users/me/addresses/{addressId}")
    void deleteAddress(@PathVariable("addressId") UUID addressId);

    @PostMapping("/api/v1/users/me/addresses/{addressId}/default")
    void setDefaultAddress(@PathVariable("addressId") UUID addressId);
}

package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Address create and update request of user-service.
 */
public record AddressRequest(
        @NotBlank @Size(max = 64) String recipientName,
        @NotBlank @Size(max = 32) String phone,
        @NotBlank @Size(max = 64) String province,
        @NotBlank @Size(max = 64) String city,
        @NotBlank @Size(max = 64) String district,
        @NotBlank @Size(max = 255) String detail,
        @Size(max = 16) String postalCode,
        Boolean isDefault) {
}

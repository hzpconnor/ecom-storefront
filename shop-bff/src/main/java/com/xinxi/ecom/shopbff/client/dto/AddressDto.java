package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Address of a customer.
 */
public record AddressDto(UUID id, String recipientName, String phone, String province, String city, String district,
        String detail, String postalCode, Boolean isDefault, Instant createdAt) {
}

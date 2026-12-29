package com.xinxi.ecom.shopbff.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Profile update request of user-service.
 */
public record UpdateProfileRequest(
        @NotBlank @Size(min = 1, max = 64) String displayName,
        @Size(max = 32) String phone) {
}

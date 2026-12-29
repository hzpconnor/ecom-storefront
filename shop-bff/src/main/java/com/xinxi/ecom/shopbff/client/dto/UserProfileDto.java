package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Customer profile of user-service.
 */
public record UserProfileDto(UUID userId, String email, String displayName, String phone, String status,
        Instant createdAt) {
}

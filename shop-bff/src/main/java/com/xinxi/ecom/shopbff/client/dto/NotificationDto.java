package com.xinxi.ecom.shopbff.client.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * In-app notification of notification-service.
 */
public record NotificationDto(UUID notificationId, UUID userId, String type, String title, String body,
        Map<String, Object> payload, Instant readAt, Instant createdAt) {
}

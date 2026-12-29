package com.xinxi.ecom.shopbff.client.dto;

import java.util.List;

/**
 * Page of notifications.
 */
public record NotificationPageDto(List<NotificationDto> items, int page, int size, long totalElements,
        int totalPages) {
}

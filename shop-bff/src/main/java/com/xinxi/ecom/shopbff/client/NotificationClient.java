package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.NotificationPageDto;
import com.xinxi.ecom.shopbff.client.dto.UnreadCountDto;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Notification endpoints of notification-service.
 */
@FeignClient(name = "notification-service", url = "${ecom.clients.notification-service.url}")
public interface NotificationClient {

    @GetMapping("/api/v1/notifications")
    NotificationPageDto listMyNotifications(@RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam("unreadOnly") boolean unreadOnly);

    @GetMapping("/api/v1/notifications/unread-count")
    UnreadCountDto getUnreadCount();

    @PostMapping("/api/v1/notifications/{notificationId}/read")
    void markRead(@PathVariable("notificationId") UUID notificationId);

    @PostMapping("/api/v1/notifications:read-all")
    void markAllRead();
}

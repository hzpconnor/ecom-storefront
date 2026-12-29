package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.NotificationPageDto;
import com.xinxi.ecom.shopbff.client.dto.UnreadCountDto;
import com.xinxi.ecom.shopbff.service.NotificationService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * In-app notifications of the signed in customer.
 */
@RestController
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public NotificationPageDto list(@RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly) {
        return notificationService.list(RequestValidation.page(page), RequestValidation.size(size), unreadOnly);
    }

    @GetMapping("/notifications/unread-count")
    public UnreadCountDto unreadCount() {
        return notificationService.unreadCount();
    }

    @PostMapping("/notifications/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable("notificationId") UUID notificationId) {
        notificationService.markRead(notificationId);
    }

    @PostMapping("/notifications:read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        notificationService.markAllRead();
    }
}

package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.client.NotificationClient;
import com.xinxi.ecom.shopbff.client.dto.NotificationPageDto;
import com.xinxi.ecom.shopbff.client.dto.UnreadCountDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * In-app notifications of the signed in customer.
 */
@Service
public class NotificationService {

    private final NotificationClient notificationClient;
    private final Downstream downstream;

    public NotificationService(NotificationClient notificationClient, Downstream downstream) {
        this.notificationClient = notificationClient;
        this.downstream = downstream;
    }

    public NotificationPageDto list(int page, int size, boolean unreadOnly) {
        return downstream.call(DownstreamClients.NOTIFICATION,
                () -> notificationClient.listMyNotifications(page, size, unreadOnly));
    }

    public UnreadCountDto unreadCount() {
        return downstream.call(DownstreamClients.NOTIFICATION, notificationClient::getUnreadCount);
    }

    public void markRead(UUID notificationId) {
        downstream.call(DownstreamClients.NOTIFICATION, () -> {
            notificationClient.markRead(notificationId);
            return null;
        });
    }

    public void markAllRead() {
        downstream.call(DownstreamClients.NOTIFICATION, () -> {
            notificationClient.markAllRead();
            return null;
        });
    }
}

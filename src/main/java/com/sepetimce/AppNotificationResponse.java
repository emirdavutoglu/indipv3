package com.sepetimce;

import java.time.LocalDateTime;

public record AppNotificationResponse(
        Long id,
        String title,
        String message,
        String channel,
        Long productId,
        String productName,
        String storeName,
        LocalDateTime createdAt,
        boolean read
) {
    public static AppNotificationResponse from(AppNotification notification) {
        PriceAlert alert = notification.getAlert();

        return new AppNotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getChannel(),
                alert.getOffer().getProduct().getId(),
                alert.getOffer().getProduct().getName(),
                alert.getOffer().getStore().getName(),
                notification.getCreatedAt(),
                notification.isRead()
        );
    }
}

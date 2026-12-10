package com.sepetimce;

import java.time.LocalDateTime;

public record AppNotificationResponse(
        Long id,
        String message,
        String productName,
        String storeName,
        LocalDateTime createdAt,
        boolean read
) {
    public static AppNotificationResponse from(AppNotification notification) {
        PriceAlert alert = notification.getAlert();

        return new AppNotificationResponse(
                notification.getId(),
                notification.getMessage(),
                alert.getOffer().getProduct().getName(),
                alert.getOffer().getStore().getName(),
                notification.getCreatedAt(),
                notification.isRead()
        );
    }
}

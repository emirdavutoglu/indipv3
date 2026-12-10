package com.sepetimce;

import java.time.LocalDateTime;

public record PriceAlertResponse(
        Long id,
        Long offerId,
        String productName,
        String storeName,
        double currentPrice,
        double targetPrice,
        String phoneNumber,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime triggeredAt
) {

    private static String mask(String phone) {
        return phone.length() < 4 ? "****"
                : "*******" + phone.substring(phone.length() - 4);
    }

    public static PriceAlertResponse from(PriceAlert alert) {
        ProductOffer offer = alert.getOffer();

        return new PriceAlertResponse(
                alert.getId(),
                offer.getId(),
                offer.getProduct().getName(),
                offer.getStore().getName(),
                offer.getPrice(),
                alert.getTargetPrice(),
                mask(alert.getPhoneNumber()),
                alert.isActive(),
                alert.getCreatedAt(),
                alert.getTriggeredAt()
        );
    }
}

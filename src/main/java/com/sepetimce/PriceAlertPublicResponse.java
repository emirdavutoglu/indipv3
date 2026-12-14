package com.sepetimce;

import java.time.LocalDateTime;

// Herkese açık alarm listesi: telefon numarası hiçbir koşulda dönmez.
public record PriceAlertPublicResponse(
        Long id,
        Long offerId,
        String productName,
        String storeName,
        double currentPrice,
        double targetPrice,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime triggeredAt
) {

    public static PriceAlertPublicResponse from(PriceAlert alert) {
        ProductOffer offer = alert.getOffer();

        return new PriceAlertPublicResponse(
                alert.getId(),
                offer.getId(),
                offer.getProduct().getName(),
                offer.getStore().getName(),
                offer.getPrice(),
                alert.getTargetPrice(),
                alert.isActive(),
                alert.getCreatedAt(),
                alert.getTriggeredAt()
        );
    }
}

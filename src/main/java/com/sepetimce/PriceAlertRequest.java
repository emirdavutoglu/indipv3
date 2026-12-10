package com.sepetimce;

public record PriceAlertRequest(
        Long offerId,
        double targetPrice,
        String phoneNumber
) {
}

package com.sepetimce;

// Fiyat çekme sonucunu durum, fiyat ve kaynak bilgisiyle taşır.
public record PriceFetchResult(
        PriceCheckStatus status,
        Double price,
        String productUrl,
        String source,
        String detail
) {

    public boolean isSuccess() {
        return status == PriceCheckStatus.SUCCESS;
    }

    public static PriceFetchResult success(double price, String productUrl,
                                           String source) {
        return new PriceFetchResult(
                PriceCheckStatus.SUCCESS, price, productUrl, source,
                "Fiyat okundu.");
    }

    public static PriceFetchResult failure(PriceCheckStatus status,
                                           String detail) {
        return new PriceFetchResult(status, null, null, null, detail);
    }
}

package com.sepetimce;

public interface PriceDataProvider {

    boolean supports(Store store);

    PriceFetchResult fetchPrice(ProductOffer offer);
}

package com.sepetimce;

import org.springframework.stereotype.Component;

@Component
public class AmazonPriceProvider implements PriceDataProvider {

    private final ProductPagePriceReader reader;

    public AmazonPriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null &&
                "amazon.com.tr".equals(store.getDomain());
    }

    @Override
    public PriceFetchResult fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer);
    }
}

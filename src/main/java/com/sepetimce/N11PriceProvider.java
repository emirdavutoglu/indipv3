package com.sepetimce;

import org.springframework.stereotype.Component;

@Component
public class N11PriceProvider implements PriceDataProvider {

    private final ProductPagePriceReader reader;

    public N11PriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null &&
                "n11.com".equals(store.getDomain());
    }

    @Override
    public PriceFetchResult fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer);
    }
}

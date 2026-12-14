package com.sepetimce;

import org.springframework.stereotype.Component;

@Component
public class TrendyolPriceProvider implements PriceDataProvider {

    private final ProductPagePriceReader reader;

    public TrendyolPriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null &&
                "trendyol.com".equals(store.getDomain());
    }

    @Override
    public PriceFetchResult fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer);
    }
}

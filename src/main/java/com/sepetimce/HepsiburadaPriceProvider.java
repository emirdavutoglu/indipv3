package com.sepetimce;

import org.springframework.stereotype.Component;

@Component
public class HepsiburadaPriceProvider implements PriceDataProvider {

    private final ProductPagePriceReader reader;

    public HepsiburadaPriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null &&
                "hepsiburada.com".equals(store.getDomain());
    }

    @Override
    public PriceFetchResult fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer);
    }
}

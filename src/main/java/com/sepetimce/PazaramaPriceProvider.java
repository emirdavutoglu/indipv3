package com.sepetimce;

import org.springframework.stereotype.Component;

@Component
public class PazaramaPriceProvider implements PriceDataProvider {

    private final ProductPagePriceReader reader;

    public PazaramaPriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null &&
                "pazarama.com".equals(store.getDomain());
    }

    @Override
    public PriceFetchResult fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer);
    }
}

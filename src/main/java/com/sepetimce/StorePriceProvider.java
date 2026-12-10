package com.sepetimce;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class StorePriceProvider implements PriceDataProvider {

    private static final Set<String> SUPPORTED_STORES = Set.of(
            "trendyol.com",
            "hepsiburada.com",
            "n11.com",
            "amazon.com.tr",
            "pazarama.com",
            "idefix.com"
    );

    private final ProductPagePriceReader reader;

    public StorePriceProvider(ProductPagePriceReader reader) {
        this.reader = reader;
    }

    @Override
    public boolean supports(Store store) {
        return store != null
                && store.getDomain() != null
                && SUPPORTED_STORES.contains(store.getDomain());
    }

    @Override
    public Optional<PriceSnapshot> fetchPrice(ProductOffer offer) {
        return reader.readPrice(offer)
                .map(price -> new PriceSnapshot(
                        price,
                        offer.getProductUrl()
                ));
    }
}

package com.sepetimce;

import java.util.Optional;

public interface PriceDataProvider {

    boolean supports(Store store);

    Optional<PriceSnapshot> fetchPrice(ProductOffer offer);
}

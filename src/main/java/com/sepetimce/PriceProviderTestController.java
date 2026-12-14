package com.sepetimce;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/fiyat-kontrol")
public class PriceProviderTestController {

    private final ProductOfferRepository offerRepository;
    private final List<PriceDataProvider> providers;

    public PriceProviderTestController(
            ProductOfferRepository offerRepository,
            List<PriceDataProvider> providers) {

        this.offerRepository = offerRepository;
        this.providers = providers;
    }

    @GetMapping("/test")
    public List<PriceTestResult> testProviders() {

        return offerRepository.findAll()
                .stream()
                .map(this::testOffer)
                .toList();
    }

    private PriceTestResult testOffer(ProductOffer offer) {

        String storeName = offer.getStore().getName();
        String productName = offer.getProduct().getName();

        Optional<PriceDataProvider> provider =
                providers.stream()
                        .filter(p -> p.supports(offer.getStore()))
                        .findFirst();

        if (provider.isEmpty()) {
            return new PriceTestResult(
                    offer.getId(),
                    productName,
                    storeName,
                    "UNSUPPORTED",
                    null,
                    "Bu mağaza için sağlayıcı bulunamadı."
            );
        }

        try {

            PriceFetchResult result =
                    provider.get().fetchPrice(offer);

            if (!result.isSuccess()) {
                return new PriceTestResult(
                        offer.getId(),
                        productName,
                        storeName,
                        result.status().name(),
                        null,
                        result.detail()
                );
            }

            return new PriceTestResult(
                    offer.getId(),
                    productName,
                    storeName,
                    "SUCCESS",
                    result.price(),
                    "Fiyat okundu. Kaynak: " + result.source()
            );

        } catch (Exception e) {

            String message = e.getMessage() != null
                    ? e.getMessage()
                    : "Bilinmeyen hata";

            return new PriceTestResult(
                    offer.getId(),
                    productName,
                    storeName,
                    PriceCheckStatus.FAILED.name(),
                    null,
                    message
            );
        }
    }

    public record PriceTestResult(
            Long offerId,
            String productName,
            String storeName,
            String status,
            Double price,
            String message
    ) {}
}

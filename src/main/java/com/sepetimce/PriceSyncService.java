package com.sepetimce;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PriceSyncService {

    private final ProductOfferRepository offerRepository;
    private final PriceHistoryService priceHistoryService;
    private final PriceAlertService priceAlertService;
    private final List<PriceDataProvider> providers;

    public PriceSyncService(
            ProductOfferRepository offerRepository,
            PriceHistoryService priceHistoryService,
            PriceAlertService priceAlertService,
            List<PriceDataProvider> providers) {

        this.offerRepository = offerRepository;
        this.priceHistoryService = priceHistoryService;
        this.priceAlertService = priceAlertService;
        this.providers = providers;
    }

    @Scheduled(fixedDelay = 1800000)
    public void syncPrices() {

        System.out.println("\n==================================");
        System.out.println("İNDİP FİYAT KONTROLÜ BAŞLADI");
        System.out.println("==================================");

        List<ProductOffer> offers = offerRepository.findAll();

        int updated = 0;
        int unchanged = 0;
        int failed = 0;
        int unsupported = 0;

        System.out.println("Teklif sayısı: " + offers.size());

        for (ProductOffer offer : offers) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }

            String productName = offer.getProduct().getName();
            String storeName = offer.getStore().getName();

            System.out.println("\nKontrol ediliyor: "
                    + storeName + " | " + productName);

            try {

                Optional<PriceDataProvider> provider =
                        providers.stream()
                                .filter(p -> p.supports(offer.getStore()))
                                .findFirst();

                if (provider.isEmpty()) {

                    offer.setLastCheckStatus("UNSUPPORTED");
                    offer.setLastCheckedAt(LocalDateTime.now());
                    offerRepository.save(offer);

                    unsupported++;

                    System.out.println("Desteklenmeyen mağaza: " + storeName);
                    continue;
                }

                Optional<PriceSnapshot> result =
                        provider.get().fetchPrice(offer);

                if (result.isEmpty()) {

                    offer.setLastCheckStatus("FAILED");
                    offer.setLastCheckedAt(LocalDateTime.now());
                    offerRepository.save(offer);

                    failed++;

                    System.out.println("Fiyat bulunamadı: " + storeName);
                    continue;
                }

                PriceSnapshot snapshot = result.get();
                double newPrice = snapshot.price();

                if (!Double.isFinite(newPrice) || newPrice <= 0) {

                    offer.setLastCheckStatus("FAILED");
                    offer.setLastCheckedAt(LocalDateTime.now());
                    offerRepository.save(offer);

                    failed++;
                    continue;
                }

                boolean priceChanged =
                        Double.compare(offer.getPrice(), newPrice) != 0;

                offer.setPrice(newPrice);

                if (snapshot.productUrl() != null
                        && !snapshot.productUrl().isBlank()) {
                    offer.setProductUrl(snapshot.productUrl());
                }

                offer.setLastCheckStatus("SUCCESS");
                offer.setLastCheckedAt(LocalDateTime.now());

                ProductOffer savedOffer =
                        offerRepository.save(offer);

                // Aynı kayıt tekrar yazılmaz; ilk doğrulama ise kaydedilir
                priceHistoryService.recordPrice(savedOffer);

                if (priceChanged) {
                    updated++;

                    System.out.println("FİYAT DEĞİŞTİ: "
                            + newPrice + " TL");

                } else {

                    unchanged++;

                    System.out.println("Fiyat değişmedi: "
                            + newPrice + " TL");
                }

                priceAlertService.checkAlerts(savedOffer);

            } catch (Exception e) {

                String message = e.getMessage() != null
                        ? e.getMessage()
                        : "Bilinmeyen hata";

                if (message.contains("HTTP 403")) {
                    offer.setLastCheckStatus("BLOCKED_403");
                } else {
                    offer.setLastCheckStatus("FAILED");
                }

                offer.setLastCheckedAt(LocalDateTime.now());
                offerRepository.save(offer);

                failed++;

                System.out.println("HATA: "
                        + storeName + " | " + message);
            }
        }

        System.out.println("\n==================================");
        System.out.println("FİYAT KONTROLÜ TAMAMLANDI");
        System.out.println("Güncellenen: " + updated);
        System.out.println("Değişmeyen: " + unchanged);
        System.out.println("Başarısız: " + failed);
        System.out.println("Desteklenmeyen: " + unsupported);
        System.out.println("==================================");
    }
}

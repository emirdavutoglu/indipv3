package com.sepetimce;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PriceHistoryService {

    private final PriceHistoryRepository priceHistoryRepository;

    public PriceHistoryService(
            PriceHistoryRepository priceHistoryRepository) {
        this.priceHistoryRepository = priceHistoryRepository;
    }

    public PriceHistory recordPrice(ProductOffer offer) {

        Optional<PriceHistory> lastHistory =
                priceHistoryRepository
                        .findFirstByOffer_IdOrderByRecordedAtDesc(
                                offer.getId());

        if (lastHistory.isPresent()
                && Double.compare(
                lastHistory.get().getPrice(),
                offer.getPrice()) == 0
                && (lastHistory.get().isVerified()
                || !"SUCCESS".equals(offer.getLastCheckStatus()))) {
            return lastHistory.get();
        }

        // Aynı fiyat son 1 saat içinde zaten kaydedildiyse tekrar yazma
        if (lastHistory.isPresent()
                && Double.compare(
                lastHistory.get().getPrice(),
                offer.getPrice()) == 0
                && lastHistory.get().getRecordedAt()
                        .isAfter(java.time.LocalDateTime.now().minusHours(1))) {
            return lastHistory.get();
        }

        PriceHistory history = new PriceHistory(
                offer.getPrice(),
                offer
        );

        return priceHistoryRepository.save(history);
    }

    public List<PriceHistoryResponse> getHistory(Long offerId) {

        return priceHistoryRepository
                .findByOffer_IdOrderByRecordedAtAsc(offerId)
                .stream()
                .map(history -> new PriceHistoryResponse(
                        history.getId(),
                        history.getPrice(),
                        history.getRecordedAt(),
                        history.isVerified()
                ))
                .toList();
    }
}

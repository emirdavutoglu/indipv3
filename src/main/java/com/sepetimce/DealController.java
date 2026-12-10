package com.sepetimce;

import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DealController {

    private final ProductOfferRepository offers;
    private final PriceHistoryRepository history;

    public DealController(ProductOfferRepository offers, PriceHistoryRepository history) {
        this.offers = offers;
        this.history = history;
    }

    public record DealResponse(Long productId, String productName, String category,
                               String storeName, double oldPrice, double price, int percent) {}

    @GetMapping("/api/firsatlar")
    public List<DealResponse> deals(
            @RequestParam(required = false) List<String> kategori) {
        LocalDateTime fresh = LocalDateTime.now().minusHours(24);
        return offers.findAll().stream()
                .filter(o -> kategori == null || kategori.contains(o.getProduct().getCategory()))
                .filter(o -> "SUCCESS".equals(o.getLastCheckStatus())
                        && o.getLastCheckedAt() != null && o.getLastCheckedAt().isAfter(fresh))
                .map(o -> DealCalculator.evaluate(
                                history.findByOffer_IdOrderByRecordedAtAsc(o.getId()).stream()
                                        .filter(PriceHistory::isVerified)
                                        .map(h -> new DealCalculator.Point(h.getPrice(), h.getRecordedAt()))
                                        .toList())
                        .filter(d -> d.current() == o.getPrice())
                        .map(d -> new DealResponse(o.getProduct().getId(), o.getProduct().getName(),
                                o.getProduct().getCategory(), o.getStore().getName(),
                                d.reference(), d.current(), d.percent()))
                        .orElse(null))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(DealResponse::percent).reversed())
                .toList();
    }
}

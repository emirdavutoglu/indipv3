package com.sepetimce;

import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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

        List<ProductOffer> eligible = offers.findAll().stream()
                .filter(o -> kategori == null || kategori.contains(o.getProduct().getCategory()))
                .filter(o -> "SUCCESS".equals(o.getLastCheckStatus())
                        && o.getLastCheckedAt() != null && o.getLastCheckedAt().isAfter(fresh))
                .toList();

        if (eligible.isEmpty()) {
            return List.of();
        }

        // N+1 yerine tek sorgu: tüm tekliflerin doğrulanmış geçmişi
        List<Long> offerIds = eligible.stream().map(ProductOffer::getId).toList();
        Map<Long, List<DealCalculator.Point>> pointsByOffer = history
                .findByOffer_IdInOrderByRecordedAtAsc(offerIds)
                .stream()
                .filter(PriceHistory::isVerified)
                .collect(Collectors.groupingBy(
                        h -> h.getOffer().getId(),
                        Collectors.mapping(
                                h -> new DealCalculator.Point(h.getPrice(), h.getRecordedAt()),
                                Collectors.toList())));

        return eligible.stream()
                .map(o -> DealCalculator.evaluate(
                                pointsByOffer.getOrDefault(o.getId(), List.of()))
                        .filter(d -> Math.abs(d.current() - o.getPrice()) < 0.01)
                        .map(d -> new DealResponse(o.getProduct().getId(), o.getProduct().getName(),
                                o.getProduct().getCategory(), o.getStore().getName(),
                                d.reference(), d.current(), d.percent()))
                        .orElse(null))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(DealResponse::percent).reversed())
                .toList();
    }
}

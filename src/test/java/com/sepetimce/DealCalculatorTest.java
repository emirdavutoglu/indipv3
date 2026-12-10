package com.sepetimce;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DealCalculatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 12, 0);

    private void check(boolean deal, double a, double b, double c) {
        var points = List.of(new DealCalculator.Point(a, NOW.minusDays(40)),
                new DealCalculator.Point(b, NOW.minusDays(10)),
                new DealCalculator.Point(c, NOW));
        assertEquals(deal, DealCalculator.evaluate(points).isPresent());
    }

    @Test
    void kurallar() {
        // eski fiyat, zam, indirim
        check(false, 1000, 1500, 1000);
        // gerçek düşüş
        check(true, 1000, 1000, 800);
        // küçük düşüş
        check(false, 1000, 1000, 960);
    }

    @Test
    void yalnizcaMagazaAdresiKabulEdilir() {
        assertEquals(true, StoreUrls.belongsTo("https://www.trendyol.com/x", "trendyol.com"));
        for (String url : new String[]{"http://localhost:8080", "javascript:alert(1)",
                "https://trendyol.com.kotu.com", "https://trendyol.com@10.0.0.1/"}) {
            assertEquals(false, StoreUrls.belongsTo(url, "trendyol.com"));
        }
    }
}

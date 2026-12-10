package com.sepetimce;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// Şeffaf fırsat kuralı. Referans = indirimden önceki 30 günün EN DÜŞÜK fiyatı,
// böylece "önce zam, sonra indirim" fırsat sayılmaz.
final class DealCalculator {

    record Point(double price, LocalDateTime at) {}

    record Deal(double reference, double current, int percent) {}

    // points: yalnızca doğrulanmış kayıtlar, eskiden yeniye
    static Optional<Deal> evaluate(List<Point> points) {
        if (points.size() < 2) return Optional.empty();
        Point now = points.get(points.size() - 1);
        LocalDateTime windowStart = now.at().minusDays(30);

        // En az 14 günlük geçmiş şart
        if (Duration.between(points.get(0).at(), now.at()).toDays() < 14) return Optional.empty();

        double reference = Double.MAX_VALUE;
        for (int i = 0; i < points.size() - 1; i++) {
            // Bir fiyat, sonraki kayda kadar geçerlidir
            if (points.get(i + 1).at().isAfter(windowStart)) {
                reference = Math.min(reference, points.get(i).price());
            }
        }

        double drop = reference - now.price();
        if (drop < 50 || drop / reference < 0.10) return Optional.empty();
        return Optional.of(new Deal(reference, now.price(), (int) (drop * 100 / reference)));
    }
}

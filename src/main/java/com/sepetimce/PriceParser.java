package com.sepetimce;

import java.util.Optional;

// Metin halindeki fiyatı sayıya çevirir. Spring'e bağlı değil, kolay test edilir.
final class PriceParser {

    // 1.299 / 42.999 / 1.234.567: her gruptan sonra tam 3 rakam = binlik ayracı
    private static final String THOUSANDS = "[1-9]\\d{0,2}((\\.\\d{3})+|(,\\d{3})+)";

    static Optional<Double> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String s = value.replace("TRY", "").replace("TL", "").replace("₺", "")
                .replaceAll("[\\s\\u00A0]+", "");

        if (s.matches(THOUSANDS)) {
            s = s.replace(".", "").replace(",", "");
        } else if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
            s = s.replace(".", "").replace(',', '.'); // 1.299,90
        } else {
            s = s.replace(",", "");                   // 1,299.90 veya 1299.90
        }

        try {
            double price = Double.parseDouble(s);
            return Double.isFinite(price) && price > 0 ? Optional.of(price) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}

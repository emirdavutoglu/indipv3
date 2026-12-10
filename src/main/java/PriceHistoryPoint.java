package com.sepetimce;

import java.time.LocalDateTime;

public record PriceHistoryPoint(
        double price,
        LocalDateTime recordedAt
) {
}

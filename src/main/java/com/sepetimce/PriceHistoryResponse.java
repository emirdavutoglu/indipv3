package com.sepetimce;

import java.time.LocalDateTime;

public record PriceHistoryResponse(
        Long id,
        double price,
        LocalDateTime recordedAt,
        boolean verified
) {
}

package com.sepetimce;

public record PushSubscriptionRequest(
        String platform,
        String endpoint,
        String phoneNumber
) {
}

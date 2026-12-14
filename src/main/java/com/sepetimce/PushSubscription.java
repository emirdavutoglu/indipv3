package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// iOS cihazlarının APNs device token kaydı.
// Bildirimler yalnızca iOS uygulamasına gönderilir; web push yoktur.
@Entity
@Table(name = "push_subscriptions")
public class PushSubscription {

    public static final String PLATFORM_APNS = "APNS";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String platform;

    // APNs device token
    @Column(nullable = false, unique = true, length = 1024)
    private String endpoint;

    // Bildirimin hangi telefon/hesapla ilişkili olduğu (opsiyonel)
    @Column(length = 32)
    private String phoneNumber;

    @Column(length = 512)
    private String userAgent;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public PushSubscription() {
    }

    public PushSubscription(String platform, String endpoint,
                            String phoneNumber, String userAgent) {
        this.platform = platform;
        this.endpoint = endpoint;
        this.phoneNumber = phoneNumber;
        this.userAgent = userAgent;
    }

    public Long getId() {
        return id;
    }

    public String getPlatform() {
        return platform;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }
}
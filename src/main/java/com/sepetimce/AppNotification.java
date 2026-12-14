package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "app_notifications")
public class AppNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String message;

    // Mevcut kayıtlarda NULL kalabilmesi için nullable
    @Column(length = 255)
    private String title;

    // IN_APP, WEB_PUSH, APNS, SMS gibi kanal bilgisi
    @Column(nullable = false)
    private String channel = "IN_APP";

    // Push/APNs için taşınacak ek veri (JSON)
    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private boolean read = false;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "alert_id", nullable = false)
    private PriceAlert alert;

    public AppNotification() {
    }

    public AppNotification(String message, PriceAlert alert) {
        this.message = message;
        this.alert = alert;
        this.createdAt = LocalDateTime.now();
        this.read = false;
    }

    public AppNotification(String title, String message, String channel,
                           String payload, PriceAlert alert) {
        this.title = title;
        this.message = message;
        this.channel = channel;
        this.payload = payload;
        this.alert = alert;
        this.createdAt = LocalDateTime.now();
        this.read = false;
    }

    public Long getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public String getTitle() {
        return title;
    }

    public String getChannel() {
        return channel;
    }

    public String getPayload() {
        return payload;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isRead() {
        return read;
    }

    public PriceAlert getAlert() {
        return alert;
    }

    public void setRead(boolean read) {
        this.read = read;
    }
}

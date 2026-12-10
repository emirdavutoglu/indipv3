package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_alerts")
public class PriceAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private double targetPrice;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private String phoneNumber;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime triggeredAt;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "offer_id", nullable = false)
    private ProductOffer offer;

    public PriceAlert() {
    }

    public PriceAlert(double targetPrice, ProductOffer offer, String phoneNumber) {
        this.targetPrice = targetPrice;
        this.offer = offer;
        this.phoneNumber = phoneNumber;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public double getTargetPrice() {
        return targetPrice;
    }

    public boolean isActive() {
        return active;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getTriggeredAt() {
        return triggeredAt;
    }

    public ProductOffer getOffer() {
        return offer;
    }

    public void setTargetPrice(double targetPrice) {
        this.targetPrice = targetPrice;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setTriggeredAt(LocalDateTime triggeredAt) {
        this.triggeredAt = triggeredAt;
    }
}

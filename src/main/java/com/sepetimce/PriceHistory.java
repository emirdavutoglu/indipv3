package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "price_history")
public class PriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private double price;

    @Column(nullable = false)
    private LocalDateTime recordedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offer_id", nullable = false)
    private ProductOffer offer;

    // Eski kayıtlarda boş kalır ve doğrulanmamış sayılır
    private Boolean verified;

    public boolean isVerified() {
        return Boolean.TRUE.equals(verified);
    }

    public PriceHistory() {
    }

    public PriceHistory(double price, ProductOffer offer) {
        this.price = price;
        this.offer = offer;
        this.recordedAt = LocalDateTime.now();
        this.verified = "SUCCESS".equals(offer.getLastCheckStatus());
    }

    public Long getId() {
        return id;
    }

    public double getPrice() {
        return price;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public ProductOffer getOffer() {
        return offer;
    }
}

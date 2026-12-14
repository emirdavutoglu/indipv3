package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Favori/ürün takibi backend kaydı.
// ownerKey: ileride JWT kullanıcı kimliği; şimdilik telefon numarası
// veya cihaz tarafından üretilen kararlı bir kimlik (localStorage'daki
// takip listesinin backend'e taşınması için kullanılır).
@Entity
@Table(name = "favorites",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"owner_key", "product_id"}))
public class Favorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_key", nullable = false, length = 128)
    private String ownerKey;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Favorite() {
    }

    public Favorite(String ownerKey, Long productId) {
        this.ownerKey = ownerKey;
        this.productId = productId;
    }

    public Long getId() {
        return id;
    }

    public String getOwnerKey() {
        return ownerKey;
    }

    public Long getProductId() {
        return productId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}

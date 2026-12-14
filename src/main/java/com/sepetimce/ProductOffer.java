package com.sepetimce;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_offers")
public class ProductOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Son doğrulanmış fiyat. Yalnızca SUCCESS durumunda güncellenir;
    // başarısız kontrollerde eski değer korunur.
    private double price;

    private String productUrl;

    private LocalDateTime lastCheckedAt;

    private String lastCheckStatus = "NOT_CHECKED";

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "store_id")
    private Store store;

    public ProductOffer() {
    }

    public ProductOffer(double price, String productUrl,
                        Product product, Store store) {
        this.price = price;
        this.productUrl = productUrl;
        this.product = product;
        this.store = store;
    }

    public Long getId() {
        return id;
    }

    public double getPrice() {
        return price;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public LocalDateTime getLastCheckedAt() {
        return lastCheckedAt;
    }

    public String getLastCheckStatus() {
        return lastCheckStatus;
    }

    public Product getProduct() {
        return product;
    }

    public Store getStore() {
        return store;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }

    public void setLastCheckedAt(LocalDateTime lastCheckedAt) {
        this.lastCheckedAt = lastCheckedAt;
    }

    public void setLastCheckStatus(String lastCheckStatus) {
        this.lastCheckStatus = lastCheckStatus;
    }
}

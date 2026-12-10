package com.sepetimce;

public class ProductOfferRequest {

    private Long productId;
    private Long storeId;
    private Double price;
    private String productUrl;
    private String barcode;

    public ProductOfferRequest() {
    }

    public Long getProductId() {
        return productId;
    }

    public Long getStoreId() {
        return storeId;
    }

    public Double getPrice() {
        return price;
    }

    public String getProductUrl() {
        return productUrl;
    }

    public String getBarcode() {
        return barcode;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public void setStoreId(Long storeId) {
        this.storeId = storeId;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public void setProductUrl(String productUrl) {
        this.productUrl = productUrl;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }
}

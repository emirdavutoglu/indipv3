package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    private final ProductOfferRepository offerRepository;

    public ProductService(ProductRepository productRepository,
                          ProductOfferRepository offerRepository) {
        this.offerRepository = offerRepository;
        this.productRepository = productRepository;
    }

    // Bütün ürünleri getir
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // Kategoriye göre ürünleri getir
    public List<Product> getProductsByCategory(String category) {
        return productRepository.findByCategory(category);
    }

    // Barkoda göre ürün bul
    public Optional<Product> getProductByBarcode(String barcode) {
        return productRepository.findByBarcode(barcode);
    }

    // Ürün adına göre ara
    public List<Product> searchProducts(String query) {
        return productRepository.findByNameContainingIgnoreCase(query);
    }

    // Yeni ürün ekle
    public Product addProduct(Product product) {

        if (product.getBarcode() != null &&
                !product.getBarcode().isBlank()) {

            Optional<Product> existing =
                    productRepository.findByBarcode(product.getBarcode());

            if (existing.isPresent()) {
                return existing.get();
            }
        }

        return productRepository.save(product);
    }

    // Ürün güncelle
    public Product updateProduct(Long id, Product updatedProduct) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Ürün bulunamadı."));

        product.setName(updatedProduct.getName());
        product.setPrice(updatedProduct.getPrice());
        product.setCategory(updatedProduct.getCategory());
        product.setStock(updatedProduct.getStock());
        product.setImageUrl(updatedProduct.getImageUrl());
        product.setBarcode(updatedProduct.getBarcode());

        return productRepository.save(product);
    }

    // Ürün sil
    public void deleteProduct(Long id) {

        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Ürün bulunamadı."));

        if (offerRepository.existsByProduct_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ürüne bağlı teklif var. Önce teklifleri silin.");
        }
        productRepository.delete(product);
    }
}

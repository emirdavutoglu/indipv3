package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/urunler")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Bütün ürünleri getir
    @GetMapping
    public List<Product> getProducts() {
        return productService.getAllProducts();
    }

    // Kategoriye göre ürün getir
    @GetMapping("/kategori/{category}")
    public List<Product> getProductsByCategory(
            @PathVariable String category) {
        return productService.getProductsByCategory(category);
    }

    // Barkoda göre ürün getir
    @GetMapping("/barkod/{barcode}")
    public Product getProductByBarcode(@PathVariable String barcode) {
        return productService.getProductByBarcode(barcode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bu barkoda ait ürün bulunamadı."));
    }

    // Ürün ara
    @GetMapping("/ara")
    public List<Product> searchProducts(@RequestParam String q) {
        return productService.searchProducts(q);
    }

    // Yeni ürün ekle
    @PostMapping
    public Product addProduct(@RequestBody Product product) {
        return productService.addProduct(product);
    }

    // Ürün güncelle
    @PutMapping("/{id}")
    public Product updateProduct(
            @PathVariable Long id,
            @RequestBody Product product) {
        return productService.updateProduct(id, product);
    }

    // Ürün sil
    @DeleteMapping("/{id}")
    public void deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
    }
}

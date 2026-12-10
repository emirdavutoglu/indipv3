package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/urun-ara")
public class StoreSearchController {

    private final ProductRepository productRepository;

    public StoreSearchController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/{productId}")
    public List<StoreSearchLink> searchStores(
            @PathVariable Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ürün bulunamadı."));

        String query = product.getName();

        if (product.getBarcode() != null
                && !product.getBarcode().isBlank()) {
            query += " " + product.getBarcode();
        }

        String encodedQuery = encode(query);

        return List.of(
                new StoreSearchLink(
                        "Trendyol",
                        "https://www.trendyol.com/sr?q=" + encodedQuery
                ),
                new StoreSearchLink(
                        "Hepsiburada",
                        "https://www.hepsiburada.com/ara?q=" + encodedQuery
                ),
                new StoreSearchLink(
                        "n11",
                        "https://www.n11.com/arama?q=" + encodedQuery
                ),
                new StoreSearchLink(
                        "Amazon",
                        "https://www.amazon.com.tr/s?k=" + encodedQuery
                ),
                new StoreSearchLink(
                        "Pazarama",
                        googleSearch("site:pazarama.com " + query)
                ),
                new StoreSearchLink(
                        "İdefix",
                        googleSearch("site:idefix.com " + query)
                )
        );
    }

    private String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private String googleSearch(String query) {
        return "https://www.google.com/search?q=" + encode(query);
    }

    public record StoreSearchLink(
            String storeName,
            String searchUrl
    ) {}
}

package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/discover")
public class ExternalProductController {

    private final ProductExternalLookupService lookupService;
    private final ProductRepository productRepository;

    public ExternalProductController(
            ProductExternalLookupService lookupService,
            ProductRepository productRepository) {
        this.lookupService = lookupService;
        this.productRepository = productRepository;
    }

    @GetMapping("/barkod/{barcode}")
    public ProductExternalLookupService.ExternalProduct findProduct(
            @PathVariable String barcode) {

        return lookupService.findByBarcode(barcode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bu barkodla ürün bulunamadı"));
    }

    @PostMapping("/kaydet/{barcode}")
    public Product saveProduct(@PathVariable String barcode) {

        var externalProduct = lookupService.findByBarcode(barcode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ürün bulunamadı"));

        var existing = productRepository.findByBarcode(barcode);

        if (existing.isPresent()) {
            return existing.get();
        }

        Product product = new Product(
                externalProduct.name(),
                0,
                "Diğer",
                0,
                externalProduct.imageUrl()
        );

        product.setBarcode(externalProduct.barcode());

        return productRepository.save(product);
    }
}

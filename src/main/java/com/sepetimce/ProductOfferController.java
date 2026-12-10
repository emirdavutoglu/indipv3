package com.sepetimce;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/teklifler")
public class ProductOfferController {

    private final ProductOfferService productOfferService;
    private final PriceHistoryService priceHistoryService;

    public ProductOfferController(
            ProductOfferService productOfferService,
            PriceHistoryService priceHistoryService) {

        this.productOfferService = productOfferService;
        this.priceHistoryService = priceHistoryService;
    }

    @GetMapping
    public List<ProductOffer> getOffers() {
        return productOfferService.getAllOffers();
    }

    @GetMapping("/urun/{productId}")
    public List<ProductOffer> getOffersByProduct(
            @PathVariable Long productId) {
        return productOfferService.getOffersByProduct(productId);
    }

    @GetMapping("/urun/{productId}/en-ucuz")
    public List<ProductOffer> getCheapestOffers(
            @PathVariable Long productId) {
        return productOfferService.getCheapestOffers(productId);
    }

    @PostMapping
    public ProductOffer addOffer(@RequestBody ProductOfferRequest request) {
        return productOfferService.addOffer(request);
    }

    @PutMapping("/{offerId}")
    public ProductOffer updatePrice(
            @PathVariable Long offerId,
            @RequestBody PriceUpdateRequest request) {
        return productOfferService.updatePrice(offerId, request);
    }

    @GetMapping("/{offerId}/fiyat-gecmisi")
    public List<PriceHistoryResponse> getPriceHistory(
            @PathVariable Long offerId) {
        return priceHistoryService.getHistory(offerId);
    }

    @DeleteMapping("/{offerId}")
    public void deleteOffer(@PathVariable Long offerId) {
        productOfferService.deleteOffer(offerId);
    }
}

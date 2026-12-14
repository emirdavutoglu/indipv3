package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProductOfferService {

    private final ProductOfferRepository productOfferRepository;
    private final ProductRepository productRepository;
    private final StoreRepository storeRepository;
    private final PriceHistoryService priceHistoryService;
    private final PriceHistoryRepository priceHistoryRepository;

    private final PriceAlertRepository priceAlertRepository;

    public ProductOfferService(
            ProductOfferRepository productOfferRepository,
            ProductRepository productRepository,
            StoreRepository storeRepository,
            PriceHistoryService priceHistoryService,
            PriceHistoryRepository priceHistoryRepository,
            PriceAlertRepository priceAlertRepository) {
        this.priceAlertRepository = priceAlertRepository;

        this.productOfferRepository = productOfferRepository;
        this.productRepository = productRepository;
        this.storeRepository = storeRepository;
        this.priceHistoryService = priceHistoryService;
        this.priceHistoryRepository = priceHistoryRepository;
    }

    public List<ProductOffer> getAllOffers() {
        return productOfferRepository.findAll();
    }

    public List<ProductOffer> getOffersByProduct(Long productId) {
        return productOfferRepository.findByProduct_Id(productId);
    }

    public List<ProductOffer> getCheapestOffers(Long productId) {
        return productOfferRepository.findByProduct_IdOrderByPriceAsc(productId);
    }

    @Transactional
    public ProductOffer addOffer(ProductOfferRequest request) {

        if (request.getPrice() == null
                || !Double.isFinite(request.getPrice())
                || request.getPrice() <= 0) {
            throw new IllegalArgumentException(
                    "Geçerli bir fiyat girilmelidir");
        }

        Product product;

        if (request.getBarcode() != null
                && !request.getBarcode().isBlank()) {

            String barcode = request.getBarcode().trim();

            product = productRepository.findByBarcode(barcode)
                    .orElseThrow(() ->
                            new ResponseStatusException(HttpStatus.NOT_FOUND, "Barkodla ürün bulunamadı"));
        } else {
            if (request.getProductId() == null) {
                throw new IllegalArgumentException(
                        "Ürün ID veya barkod gerekli");
            }

            product = productRepository.findById(request.getProductId())
                    .orElseThrow(() ->
                            new ResponseStatusException(HttpStatus.NOT_FOUND, "Ürün bulunamadı"));
        }

        if (request.getStoreId() == null) {
            throw new IllegalArgumentException("Mağaza ID gerekli");
        }

        Store store = storeRepository.findById(request.getStoreId())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Mağaza bulunamadı"));

        checkUrl(request.getProductUrl(), store);
        String productUrl = normalizeUrl(request.getProductUrl(), store);

        List<ProductOffer> existingOffers =
                productOfferRepository.findByProduct_Id(product.getId());

        for (ProductOffer existing : existingOffers) {

            if (existing.getStore().getId().equals(store.getId())) {

                existing.setPrice(request.getPrice());

                if (productUrl != null && !productUrl.isBlank()) {
                    existing.setProductUrl(productUrl);
                }

                existing.setLastCheckedAt(null);
                existing.setLastCheckStatus("NOT_CHECKED");

                ProductOffer updated =
                        productOfferRepository.save(existing);

                priceHistoryService.recordPrice(updated);

                return updated;
            }
        }

        ProductOffer offer = new ProductOffer(
                request.getPrice(),
                productUrl,
                product,
                store
        );

        offer.setLastCheckStatus("NOT_CHECKED");

        ProductOffer savedOffer =
                productOfferRepository.save(offer);

        priceHistoryService.recordPrice(savedOffer);

        return savedOffer;
    }

    @Transactional
    public ProductOffer updatePrice(
            Long offerId,
            PriceUpdateRequest request) {

        if (request.getPrice() == null
                || !Double.isFinite(request.getPrice())
                || request.getPrice() <= 0) {
            throw new IllegalArgumentException(
                    "Geçerli bir fiyat girilmelidir");
        }

        ProductOffer offer = productOfferRepository.findById(offerId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Teklif bulunamadı"));

        checkUrl(request.getProductUrl(), offer.getStore());
        String productUrl = normalizeUrl(request.getProductUrl(), offer.getStore());
        offer.setPrice(request.getPrice());

        if (productUrl != null && !productUrl.isBlank()) {
            offer.setProductUrl(productUrl);
        }

        offer.setLastCheckedAt(null);
        offer.setLastCheckStatus("NOT_CHECKED");

        ProductOffer updatedOffer =
                productOfferRepository.save(offer);

        priceHistoryService.recordPrice(updatedOffer);

        return updatedOffer;
    }

    private String normalizeUrl(String url, Store store) {
        if (url == null || url.isBlank()) {
            return url;
        }
        String normalized = StoreUrls.normalizeProductUrl(url, store.getDomain());
        if (normalized == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ürün linki mağazanın alan adına ait olmalı.");
        }
        return normalized;
    }

    private void checkUrl(String url, Store store) {
        if (url != null && !url.isBlank()
                && !StoreUrls.belongsTo(url, store.getDomain())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ürün linki mağazanın alan adına ait olmalı.");
        }
    }

    @Transactional
    public void deleteOffer(Long offerId) {

        ProductOffer offer = productOfferRepository.findById(offerId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Teklif bulunamadı"));

        if (priceAlertRepository.existsByOffer_Id(offerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bu teklife bağlı alarm var. Önce alarmı silin.");
        }
        priceHistoryRepository.deleteByOffer_Id(offerId);
        productOfferRepository.delete(offer);
    }
}

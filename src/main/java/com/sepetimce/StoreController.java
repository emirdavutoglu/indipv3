package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/magazalar")
public class StoreController {

    private final StoreRepository storeRepository;

    private final ProductOfferRepository offerRepository;

    public StoreController(StoreRepository storeRepository,
                           ProductOfferRepository offerRepository) {
        this.offerRepository = offerRepository;
        this.storeRepository = storeRepository;
    }

    @GetMapping
    public List<Store> getStores() {
        return storeRepository.findAll();
    }

    @PostMapping
    public Store addStore(@RequestBody Store store) {
        validateWebsiteUrl(store.getWebsiteUrl());
        return storeRepository.save(store);
    }

    private void validateWebsiteUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "websiteUrl gerekli.");
        }
        try {
            URI uri = URI.create(url.trim());
            String scheme = uri.getScheme();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http")
                         || scheme.equalsIgnoreCase("https"))) {
                throw new IllegalArgumentException();
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Geçerli bir http/https websiteUrl girin.");
        }
    }
    @DeleteMapping("/{id}")
    public void deleteStore(@PathVariable Long id) {
        if (offerRepository.existsByStore_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Mağazaya bağlı teklif var. Önce teklifleri silin.");
        }
        storeRepository.deleteById(id);
    }
}

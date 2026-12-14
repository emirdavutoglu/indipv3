package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

// Favori/ürün takibi API'si.
// ownerKey parametresi ileride JWT kullanıcı kimliğiyle değiştirilecek;
// şimdilik telefon numarası veya cihaz kimliği kabul edilir.
@RestController
@RequestMapping("/api/favoriler")
public class FavoriteController {

    private final FavoriteRepository repository;

    public FavoriteController(FavoriteRepository repository) {
        this.repository = repository;
    }

    // targetPrice: null = değişiklik yok, 0 = hedefi temizle, >0 = hedefi ayarla
    public record FavoriteRequest(String sahip, Long productId,
                                  Double targetPrice) {}

    public record FavoriteResponse(Long id, Long productId,
                                   Double targetPrice,
                                   LocalDateTime createdAt) {
        static FavoriteResponse from(Favorite f) {
            return new FavoriteResponse(f.getId(), f.getProductId(),
                    f.getTargetPrice(), f.getCreatedAt());
        }
    }

    @GetMapping
    public List<FavoriteResponse> getByOwner(@RequestParam String sahip) {
        return repository.findByOwnerKeyOrderByCreatedAtDesc(sahip)
                .stream().map(FavoriteResponse::from).toList();
    }

    @PostMapping
    public FavoriteResponse add(@RequestBody FavoriteRequest request) {
        validate(request);

        Favorite favorite = repository
                .findByOwnerKeyAndProductId(request.sahip(), request.productId())
                .orElseGet(() -> new Favorite(
                        request.sahip(), request.productId()));

        uygulaHedef(favorite, request.targetPrice());

        return FavoriteResponse.from(repository.save(favorite));
    }

    // null = dokunma, <=0 = temizle, >0 = ayarla
    private void uygulaHedef(Favorite favorite, Double targetPrice) {
        if (targetPrice == null) {
            return;
        }
        if (targetPrice <= 0) {
            favorite.setTargetPrice(null);
        } else {
            favorite.setTargetPrice(targetPrice);
        }
    }

    @DeleteMapping
    public void remove(@RequestParam String sahip,
                       @RequestParam Long productId) {
        repository.deleteByOwnerKeyAndProductId(sahip, productId);
    }

    private void validate(FavoriteRequest request) {
        if (request.sahip() == null || request.sahip().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "sahip parametresi gerekli.");
        }
        if (request.productId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "productId gerekli.");
        }
        if (request.targetPrice() != null
                && (request.targetPrice().isNaN()
                    || request.targetPrice().isInfinite())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Geçersiz hedef fiyat.");
        }
    }
}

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

    public record FavoriteRequest(String sahip, Long productId) {}

    public record FavoriteResponse(Long id, Long productId,
                                   LocalDateTime createdAt) {
        static FavoriteResponse from(Favorite f) {
            return new FavoriteResponse(f.getId(), f.getProductId(),
                    f.getCreatedAt());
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

        return repository
                .findByOwnerKeyAndProductId(request.sahip(), request.productId())
                .map(FavoriteResponse::from)
                .orElseGet(() -> FavoriteResponse.from(
                        repository.save(new Favorite(
                                request.sahip(), request.productId()))));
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
    }
}

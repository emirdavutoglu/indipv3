package com.sepetimce;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// iOS cihazlarının APNs device token kaydı.
// Bildirimler yalnızca iOS uygulamasına gönderilecektir; web push yoktur.
@RestController
@RequestMapping("/api/bildirim-cihazlari")
public class PushSubscriptionController {

    private final PushSubscriptionRepository repository;

    public PushSubscriptionController(PushSubscriptionRepository repository) {
        this.repository = repository;
    }

    @PostMapping
    public PushSubscription register(
            @RequestBody PushSubscriptionRequest request,
            HttpServletRequest httpRequest) {

        String platform = request.platform() == null
                ? PushSubscription.PLATFORM_APNS
                : request.platform().toUpperCase();

        if (!PushSubscription.PLATFORM_APNS.equals(platform)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Yalnızca APNS platformu desteklenir.");
        }

        if (request.endpoint() == null || request.endpoint().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cihaz token'ı boş olamaz.");
        }

        // Aynı token için kayıt güncellenir (upsert)
        return repository.findByEndpoint(request.endpoint())
                .map(existing -> {
                    existing.setPlatform(platform);
                    existing.setPhoneNumber(request.phoneNumber());
                    existing.setUserAgent(httpRequest.getHeader("User-Agent"));
                    return repository.save(existing);
                })
                .orElseGet(() -> repository.save(new PushSubscription(
                        platform,
                        request.endpoint(),
                        request.phoneNumber(),
                        httpRequest.getHeader("User-Agent")
                )));
    }

    @DeleteMapping
    public void unregister(@RequestParam String endpoint) {
        repository.deleteByEndpoint(endpoint);
    }

    @GetMapping
    public List<PushSubscription> getByPhone(@RequestParam String telefon) {
        return repository.findByPhoneNumber(telefon);
    }
}

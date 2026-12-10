package com.sepetimce;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/alarmlar")
public class PriceAlertController {

    private final PriceAlertService alertService;

    public PriceAlertController(PriceAlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    public PriceAlertResponse createAlert(
            @RequestBody PriceAlertRequest request) {

        PriceAlert alert = alertService.createAlert(
                request.offerId(),
                request.targetPrice(),
                request.phoneNumber()
        );

        return PriceAlertResponse.from(alert);
    }

    @GetMapping
    public List<PriceAlertResponse> getAllAlerts() {
        return alertService.getAllAlerts()
                .stream()
                .map(PriceAlertResponse::from)
                .toList();
    }

    @GetMapping("/urun/{productId}")
    public List<PriceAlertResponse> getProductAlerts(
            @PathVariable Long productId) {

        return alertService.getProductAlerts(productId)
                .stream()
                .map(PriceAlertResponse::from)
                .toList();
    }

    @PutMapping("/{alertId}")
    public PriceAlertResponse updateAlert(
            @PathVariable Long alertId,
            @RequestParam double targetPrice,
            @RequestParam String telefon) {
        alertService.checkOwner(alertId, telefon);

        return PriceAlertResponse.from(
                alertService.updateAlert(alertId, targetPrice)
        );
    }

    @DeleteMapping("/{alertId}")
    public void deleteAlert(@PathVariable Long alertId,
                            @RequestParam String telefon) {
        alertService.checkOwner(alertId, telefon);
        alertService.deleteAlert(alertId);
    }
}

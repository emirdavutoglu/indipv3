package com.sepetimce;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PriceAlertService {

    private final PriceAlertRepository alertRepository;
    private final ProductOfferRepository offerRepository;
    private final AppNotificationService notificationService;

    public PriceAlertService(
            PriceAlertRepository alertRepository,
            ProductOfferRepository offerRepository,
            AppNotificationService notificationService) {

        this.alertRepository = alertRepository;
        this.offerRepository = offerRepository;
        this.notificationService = notificationService;
    }

    public PriceAlert createAlert(
            Long offerId,
            double targetPrice,
            String phoneNumber) {

        if (targetPrice <= 0 || !Double.isFinite(targetPrice)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Hedef fiyat sıfırdan büyük olmalıdır."
            );
        }

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Telefon numarası boş olamaz."
            );
        }

        ProductOffer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Ürün teklifi bulunamadı."
                ));

        PriceAlert alert = new PriceAlert(
                targetPrice,
                offer,
                phoneNumber
        );

        return alertRepository.save(alert);
    }

    public List<PriceAlert> getAllAlerts() {
        return alertRepository.findAll();
    }

    public List<PriceAlert> getProductAlerts(Long productId) {
        return alertRepository.findByOffer_Product_Id(productId);
    }

    // Alarmı yalnızca numarayı bilen değiştirebilir
    public void checkOwner(Long alertId, String phone) {
        if (alertRepository.findById(alertId)
                .filter(a -> a.getPhoneNumber().equals(phone)).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Alarm bulunamadı.");
        }
    }

    public PriceAlert updateAlert(
            Long alertId,
            double targetPrice) {

        if (targetPrice <= 0 || !Double.isFinite(targetPrice)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Hedef fiyat sıfırdan büyük olmalıdır."
            );
        }

        PriceAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alarm bulunamadı."
                ));

        alert.setTargetPrice(targetPrice);
        alert.setActive(true);
        alert.setTriggeredAt(null);

        return alertRepository.save(alert);
    }

    @Transactional
    public void deleteAlert(Long alertId) {
        if (!alertRepository.existsById(alertId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Alarm bulunamadı."
            );
        }

        notificationService.deleteForAlert(alertId);
        alertRepository.deleteById(alertId);
    }

    // Fiyat hedefe ulaştığında alarmı tetikler.
    @Transactional
    public void checkAlerts(ProductOffer offer) {

        List<PriceAlert> alerts =
                alertRepository.findByOffer_IdAndActiveTrue(
                        offer.getId()
                );

        for (PriceAlert alert : alerts) {

            if (offer.getPrice() <= alert.getTargetPrice()) {

                alert.setActive(false);
                alert.setTriggeredAt(LocalDateTime.now());

                PriceAlert savedAlert = alertRepository.save(alert);

                String message =
                        offer.getProduct().getName()
                                + " ürününün fiyatı hedeflediğin "
                                + alert.getTargetPrice()
                                + " TL seviyesine düştü!";

                // Veritabanı sütunu en fazla 255 karakter alır
                if (message.length() > 255) {
                    message = message.substring(0, 255);
                }

                notificationService.createNotification(
                        message,
                        savedAlert
                );

                System.out.println(
                        "FİYAT ALARMI TETİKLENDİ: "
                                + offer.getProduct().getName()
                                + " | Hedef: "
                                + alert.getTargetPrice()
                                + " | Telefon: "
                                + alert.getPhoneNumber()
                );
            }
        }
    }
}

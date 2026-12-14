package com.sepetimce;

import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class AppNotificationService {

    private final AppNotificationRepository repository;
    private final ObjectMapper objectMapper;

    public AppNotificationService(AppNotificationRepository repository,
                                  ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void deleteForAlert(Long alertId) {
        repository.deleteByAlert_Id(alertId);
    }

    // Ortak bildirim kaydı oluşturur.
    // Bildirimler yalnızca iOS uygulamasına yöneliktir; APNs gönderimi
    // gelecekteki entegrasyonda bu kayıtlar üzerinden yapılacaktır.
    public AppNotification createNotification(
            String message, PriceAlert alert) {

        return repository.save(buildNotification(message, alert));
    }

    private AppNotification buildNotification(
            String message, PriceAlert alert) {

        ProductOffer offer = alert.getOffer();
        Product product = offer.getProduct();

        String title = "Fiyat alarmı: " + product.getName();

        String payload;
        try {
            payload = objectMapper.writeValueAsString(Map.of(
                    "title", title,
                    "message", message,
                    "productId", product.getId(),
                    "offerId", offer.getId(),
                    "productName", product.getName(),
                    "price", offer.getPrice(),
                    "targetPrice", alert.getTargetPrice(),
                    "url", "/urun.html?id=" + product.getId()
            ));
        } catch (Exception e) {
            payload = null;
        }

        return new AppNotification(
                title,
                message,
                "APNS",
                payload,
                alert
        );
    }

    public List<AppNotificationResponse> getNotifications(
            String phoneNumber) {

        return repository
                .findByAlert_PhoneNumberOrderByCreatedAtDesc(phoneNumber)
                .stream()
                .map(AppNotificationResponse::from)
                .toList();
    }

    public AppNotificationResponse markAsRead(
            Long notificationId, String phoneNumber) {

        AppNotification notification = repository
                .findByIdAndAlert_PhoneNumber(
                        notificationId, phoneNumber)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Bildirim bulunamadı."
                ));

        notification.setRead(true);

        return AppNotificationResponse.from(
                repository.save(notification));
    }
}

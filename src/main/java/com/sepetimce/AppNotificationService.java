package com.sepetimce;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AppNotificationService {

    private final AppNotificationRepository repository;

    public AppNotificationService(AppNotificationRepository repository) {
        this.repository = repository;
    }

    public void deleteForAlert(Long alertId) {
        repository.deleteByAlert_Id(alertId);
    }

    public AppNotification createNotification(
            String message, PriceAlert alert) {

        return repository.save(
                new AppNotification(message, alert));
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

package com.sepetimce;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/bildirimler")
public class AppNotificationController {

    private final AppNotificationService notificationService;

    public AppNotificationController(
            AppNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<AppNotificationResponse> getNotifications(
            @RequestParam String telefon) {

        return notificationService.getNotifications(telefon);
    }

    @PutMapping("/{id}/okundu")
    public AppNotificationResponse markAsRead(
            @PathVariable Long id,
            @RequestParam String telefon) {

        return notificationService.markAsRead(id, telefon);
    }
}

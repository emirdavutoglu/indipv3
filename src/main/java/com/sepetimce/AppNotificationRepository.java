package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AppNotificationRepository extends JpaRepository<AppNotification, Long> {

    void deleteByAlert_Id(Long alertId);

    List<AppNotification> findByAlert_PhoneNumberOrderByCreatedAtDesc(String phoneNumber);

    Optional<AppNotification> findByIdAndAlert_PhoneNumber(Long id, String phoneNumber);
}
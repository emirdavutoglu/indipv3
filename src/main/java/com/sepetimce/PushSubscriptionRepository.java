package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    Optional<PushSubscription> findByEndpoint(String endpoint);

    List<PushSubscription> findByPhoneNumber(String phoneNumber);

    List<PushSubscription> findByPlatform(String platform);

    void deleteByEndpoint(String endpoint);
}

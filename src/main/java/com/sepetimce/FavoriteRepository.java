package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FavoriteRepository extends JpaRepository<Favorite, Long> {

    List<Favorite> findByOwnerKeyOrderByCreatedAtDesc(String ownerKey);

    Optional<Favorite> findByOwnerKeyAndProductId(String ownerKey, Long productId);

    void deleteByOwnerKeyAndProductId(String ownerKey, Long productId);
}

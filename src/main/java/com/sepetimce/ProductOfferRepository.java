package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductOfferRepository extends JpaRepository<ProductOffer, Long> {

    List<ProductOffer> findByProduct_Id(Long productId);

    boolean existsByProduct_Id(Long productId);

    boolean existsByStore_Id(Long storeId);

    List<ProductOffer> findByProduct_IdOrderByPriceAsc(Long productId);

    boolean existsByProduct_IdAndStore_Id(Long productId, Long storeId);
}
package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PriceAlertRepository extends JpaRepository<PriceAlert, Long> {

    List<PriceAlert> findByOffer_IdAndActiveTrue(Long offerId);

    List<PriceAlert> findByActiveTrue();

    boolean existsByOffer_Id(Long offerId);

    List<PriceAlert> findByOffer_Product_Id(Long productId);
}

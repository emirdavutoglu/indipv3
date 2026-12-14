package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    List<PriceHistory> findByOffer_IdOrderByRecordedAtAsc(Long offerId);

    List<PriceHistory> findByOffer_IdInOrderByRecordedAtAsc(Collection<Long> offerIds);

    Optional<PriceHistory> findFirstByOffer_IdOrderByRecordedAtDesc(Long offerId);

    void deleteByOffer_Id(Long offerId);
}

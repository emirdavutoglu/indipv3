package com.sepetimce;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductOfferRepository extends JpaRepository<ProductOffer, Long> {

    // product ve store tek sorguda çekilir; N+1 önlenir.
    @EntityGraph(attributePaths = {"product", "store"})
    @Override
    List<ProductOffer> findAll();

    @EntityGraph(attributePaths = {"product", "store"})
    List<ProductOffer> findByProduct_Id(Long productId);

    boolean existsByProduct_Id(Long productId);

    boolean existsByStore_Id(Long storeId);

    @EntityGraph(attributePaths = {"product", "store"})
    List<ProductOffer> findByProduct_IdOrderByPriceAsc(Long productId);

    boolean existsByProduct_IdAndStore_Id(Long productId, Long storeId);
}
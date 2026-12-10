package com.sepetimce;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository
        extends JpaRepository<Product, Long> {

    List<Product> findByCategory(String category);

    Optional<Product> findByBarcode(String barcode);

    List<Product> findByNameContainingIgnoreCase(String name);

    Optional<Product> findFirstByNameIgnoreCase(String name);

    boolean existsByBarcode(String barcode);

    boolean existsByNameIgnoreCase(String name);
}

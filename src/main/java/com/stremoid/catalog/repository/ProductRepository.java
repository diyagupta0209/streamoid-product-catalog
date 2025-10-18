package com.streamoid.catalog.repository;

import com.streamoid.catalog.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA Repository for Product entities.
 * Includes custom methods for filtering and searching.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    /**
     * Finds products by brand, color, and price range.
     * Spring Data JPA automatically generates the query based on method name.
     */
    List<Product> findByBrandIgnoreCaseAndColorIgnoreCaseAndPriceBetween(String brand, String color, double minPrice, double maxPrice);

    List<Product> findByBrandIgnoreCaseAndPriceBetween(String brand, double minPrice, double maxPrice);

    List<Product> findByColorIgnoreCaseAndPriceBetween(String color, double minPrice, double maxPrice);

    List<Product> findByPriceBetween(double minPrice, double maxPrice);
}

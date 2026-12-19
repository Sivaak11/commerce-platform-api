package com.commerce.repository;

import com.commerce.domain.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {

    Page<Product> findByPrimaryProductCategoryId(String primaryProductCategoryId, Pageable pageable);

    List<Product> findByBrandNameIgnoreCase(String brandName);

    Page<Product> findByProductNameContainingIgnoreCaseOrInternalNameContainingIgnoreCase(
            String productName, String internalName, Pageable pageable);
}

package com.commerce.repository;

import com.commerce.domain.entity.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductCategoryRepository extends JpaRepository<ProductCategory, String> {

    List<ProductCategory> findByIsActiveTrueOrderByCategoryLevelAscDisplayOrderAscCategoryNameAsc();

    Optional<ProductCategory> findBySlugIgnoreCase(String slug);

    Optional<ProductCategory> findByCategoryIdOrSlugIgnoreCase(String categoryId, String slug);
}

package com.commerce.repository;

import com.commerce.domain.entity.StorefrontProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StorefrontProductRepository
        extends JpaRepository<StorefrontProduct, String>, JpaSpecificationExecutor<StorefrontProduct> {

    @Query("SELECT sp.brandName, COUNT(sp) FROM StorefrontProduct sp WHERE sp.isActive = true GROUP BY sp.brandName ORDER BY COUNT(sp) DESC")
    List<Object[]> countActiveByBrand();

    @Query("SELECT sp.primaryCategoryId, COUNT(sp) FROM StorefrontProduct sp WHERE sp.isActive = true GROUP BY sp.primaryCategoryId")
    List<Object[]> countActiveByPrimaryCategory();

    @Query(value = "SELECT DISTINCT sp.product_id FROM catalog_schema.storefront_product sp "
            + "JOIN catalog_schema.product_category_member pcm ON pcm.product_id = sp.product_id "
            + "JOIN catalog_schema.product_category pc ON pc.category_id = pcm.product_category_id "
            + "WHERE sp.is_active = true AND ("
            + "LOWER(pc.category_id) = LOWER(:cat) OR LOWER(pc.slug) = LOWER(:cat) "
            + "OR pc.trail_ids LIKE CONCAT('%', :catIdPattern, '%'))", nativeQuery = true)
    List<String> findProductIdsInCategorySubtree(@Param("cat") String category,
                                                 @Param("catIdPattern") String catIdPattern);

    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE catalog_schema.storefront_product SET total_stock = "
            + "CASE WHEN total_stock >= :qty THEN total_stock - :qty ELSE 0 END "
            + "WHERE product_id = :productId", nativeQuery = true)
    int decrementTotalStock(@Param("productId") String productId, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE StorefrontProduct sp SET sp.totalStock = sp.totalStock + :qty "
            + "WHERE sp.productId = :productId")
    int restoreTotalStock(@Param("productId") String productId, @Param("qty") int qty);
}

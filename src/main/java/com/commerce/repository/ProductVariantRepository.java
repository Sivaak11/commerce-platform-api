package com.commerce.repository;

import com.commerce.domain.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, String> {

    List<ProductVariant> findByParentProductIdAndIsActiveTrueOrderByColorAscSizeAsc(String parentProductId);

    List<ProductVariant> findByParentProductIdInAndIsActiveTrue(Collection<String> parentProductIds);

    @Query("SELECT pv.colorFamily, COUNT(DISTINCT pv.parentProductId) FROM ProductVariant pv "
            + "WHERE pv.isActive = true AND pv.colorFamily IS NOT NULL AND pv.parentProductId IN :productIds "
            + "GROUP BY pv.colorFamily ORDER BY COUNT(DISTINCT pv.parentProductId) DESC")
    List<Object[]> countColorFamiliesForProducts(@Param("productIds") Collection<String> productIds);

    @Query("SELECT pv.size, COUNT(DISTINCT pv.parentProductId) FROM ProductVariant pv "
            + "WHERE pv.isActive = true AND pv.size IS NOT NULL AND pv.parentProductId IN :productIds "
            + "GROUP BY pv.size ORDER BY COUNT(DISTINCT pv.parentProductId) DESC")
    List<Object[]> countSizesForProducts(@Param("productIds") Collection<String> productIds);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ProductVariant pv SET pv.stockQty = pv.stockQty - :qty "
            + "WHERE pv.variantProductId = :variantId AND pv.stockQty >= :qty")
    int decrementVariantStock(@Param("variantId") String variantId, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE ProductVariant pv SET pv.stockQty = pv.stockQty + :qty "
            + "WHERE pv.variantProductId = :variantId")
    int restoreVariantStock(@Param("variantId") String variantId, @Param("qty") int qty);
}

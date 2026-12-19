package com.commerce.repository;

import com.commerce.domain.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, String> {

    @Modifying(flushAutomatically = true)
    @Query("UPDATE InventoryItem i SET i.availableQty = i.availableQty - :qty, "
            + "i.reservedQty = i.reservedQty + :qty, i.version = i.version + 1, i.lastUpdatedStamp = :now "
            + "WHERE i.productId = :productId AND i.availableQty >= :qty")
    int decrementAvailableStock(@Param("productId") String productId,
                                @Param("qty") int qty,
                                @Param("now") OffsetDateTime now);

    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE main_schema.inventory_items SET available_qty = available_qty + :qty, "
            + "reserved_qty = CASE WHEN reserved_qty >= :qty THEN reserved_qty - :qty ELSE 0 END, "
            + "version = version + 1, last_updated_stamp = :now "
            + "WHERE product_id = :productId", nativeQuery = true)
    int restoreAvailableStock(@Param("productId") String productId,
                              @Param("qty") int qty,
                              @Param("now") OffsetDateTime now);
}

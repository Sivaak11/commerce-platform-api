package com.commerce.repository;

import com.commerce.domain.entity.WishlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WishlistItemRepository extends JpaRepository<WishlistItem, String> {

    List<WishlistItem> findByUserLoginIdOrderByCreatedStampDesc(String userLoginId);

    Optional<WishlistItem> findByUserLoginIdAndProductId(String userLoginId, String productId);

    boolean existsByUserLoginIdAndProductId(String userLoginId, String productId);
}

package com.commerce.repository;

import com.commerce.domain.entity.ShoppingCart;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, String> {

    @EntityGraph(attributePaths = "items")
    Optional<ShoppingCart> findWithItemsByCartId(String cartId);
}

package com.commerce.repository;

import com.commerce.domain.entity.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    Page<Order> findByUserLoginIdOrderByCreatedStampDesc(String userLoginId, Pageable pageable);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsByOrderIdAndUserLoginId(String orderId, String userLoginId);

    @EntityGraph(attributePaths = "items")
    Optional<Order> findWithItemsByOrderId(String orderId);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);
}

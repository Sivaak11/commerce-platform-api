package com.commerce.repository;

import com.commerce.domain.entity.RazorPayPaymentDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RazorPayPaymentDetailsRepository extends JpaRepository<RazorPayPaymentDetails, String> {

    Optional<RazorPayPaymentDetails> findByRazorPayOrderId(String razorPayOrderId);
}

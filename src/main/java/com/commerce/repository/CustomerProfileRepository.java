package com.commerce.repository;

import com.commerce.domain.entity.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, String> {

    Optional<CustomerProfile> findByUserLoginId(String userLoginId);

    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);
}

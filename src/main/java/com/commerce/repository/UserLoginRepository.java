package com.commerce.repository;

import com.commerce.domain.entity.UserLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserLoginRepository extends JpaRepository<UserLogin, String> {

    Optional<UserLogin> findByUserLoginIdAndEnabled(String userLoginId, String enabled);

    Optional<UserLogin> findByPartyId(String partyId);
}

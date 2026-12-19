package com.commerce.repository;

import com.commerce.domain.entity.ProductCategoryMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductCategoryMemberRepository
        extends JpaRepository<ProductCategoryMember, ProductCategoryMember.MemberId> {

    List<ProductCategoryMember> findByProductId(String productId);
}

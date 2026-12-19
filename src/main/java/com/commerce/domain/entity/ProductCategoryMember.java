package com.commerce.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.IdClass;
import javax.persistence.Table;
import java.io.Serializable;

@Entity
@Table(name = "product_category_member", schema = "catalog_schema")
@IdClass(ProductCategoryMember.MemberId.class)
@Getter
@Setter
@NoArgsConstructor
public class ProductCategoryMember implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Id
    @Column(name = "product_category_id", length = 60, nullable = false)
    private String productCategoryId;

    @Column(name = "is_primary", nullable = false)
    private Boolean isPrimary = Boolean.FALSE;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 0;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberId implements Serializable {
        private String productId;
        private String productCategoryId;
    }
}

package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Table(name = "product_variant", schema = "catalog_schema")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "variant_product_id", length = 40, nullable = false)
    private String variantProductId;

    @Column(name = "parent_product_id", length = 40, nullable = false)
    private String parentProductId;

    @Column(name = "sku_code", length = 160, nullable = false)
    private String skuCode;

    @Column(name = "variant_name", length = 300, nullable = false)
    private String variantName;

    @Column(name = "color", length = 100)
    private String color;

    @Column(name = "color_family", length = 80)
    private String colorFamily;

    @Column(name = "color_code_id", length = 40)
    private String colorCodeId;

    @Column(name = "swatch_url", length = 1000)
    private String swatchUrl;

    @Column(name = "size", length = 60)
    private String size;

    @Column(name = "size_width", length = 40)
    private String sizeWidth;

    @Column(name = "small_image_url", length = 1000)
    private String smallImageUrl;

    @Column(name = "medium_image_url", length = 1000)
    private String mediumImageUrl;

    @Column(name = "unit_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "currency", length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "stock_qty", nullable = false)
    private Integer stockQty;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;
}

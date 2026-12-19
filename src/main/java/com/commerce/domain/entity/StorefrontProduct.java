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
import java.time.OffsetDateTime;

@Entity
@Table(name = "storefront_product", schema = "catalog_schema")
@Getter
@Setter
@NoArgsConstructor
public class StorefrontProduct implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "sku_code", length = 100, nullable = false)
    private String skuCode;

    @Column(name = "product_name", length = 300, nullable = false)
    private String productName;

    @Column(name = "brand_id", length = 60)
    private String brandId;

    @Column(name = "brand_name", length = 160, nullable = false)
    private String brandName;

    @Column(name = "primary_category_id", length = 60, nullable = false)
    private String primaryCategoryId;

    @Column(name = "category_trail_ids", length = 500, nullable = false)
    private String categoryTrailIds;

    @Column(name = "category_trail_names", length = 1000, nullable = false)
    private String categoryTrailNames;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "long_description", columnDefinition = "TEXT")
    private String longDescription;

    @Column(name = "primary_image_url", length = 1000, nullable = false)
    private String primaryImageUrl;

    @Column(name = "thumbnail_image_url", length = 1000)
    private String thumbnailImageUrl;

    @Column(name = "base_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal basePrice;

    @Column(name = "min_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal minPrice;

    @Column(name = "max_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal maxPrice;

    @Column(name = "currency", length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "price_source", length = 60, nullable = false)
    private String priceSource;

    @Column(name = "variant_count", nullable = false)
    private Integer variantCount;

    @Column(name = "total_stock", nullable = false)
    private Integer totalStock;

    @Column(name = "featured_rank", nullable = false)
    private Integer featuredRank;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

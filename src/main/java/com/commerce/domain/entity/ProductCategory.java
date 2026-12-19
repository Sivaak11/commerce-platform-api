package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "product_category", schema = "catalog_schema")
@Getter
@Setter
@NoArgsConstructor
public class ProductCategory implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "category_id", length = 60, nullable = false)
    private String categoryId;

    @Column(name = "parent_category_id", length = 60)
    private String parentCategoryId;

    @Column(name = "category_name", length = 160, nullable = false)
    private String categoryName;

    @Column(name = "slug", length = 180, nullable = false)
    private String slug;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "category_level", nullable = false)
    private Integer categoryLevel;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder;

    @Column(name = "trail_ids", length = 500, nullable = false)
    private String trailIds;

    @Column(name = "trail_names", length = 1000, nullable = false)
    private String trailNames;

    @Column(name = "direct_product_count", nullable = false)
    private Integer directProductCount;

    @Column(name = "product_count", nullable = false)
    private Integer productCount;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = Boolean.TRUE;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "product", schema = "catalog_schema")
@Getter
@Setter
@NoArgsConstructor
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "product_type_id", length = 40)
    private String productTypeId;

    @Column(name = "primary_product_category_id", length = 40)
    private String primaryProductCategoryId;

    @Column(name = "internal_name", length = 255)
    private String internalName;

    @Column(name = "brand_name", length = 100)
    private String brandName;

    @Column(name = "product_name", length = 255)
    private String productName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "long_description", columnDefinition = "TEXT")
    private String longDescription;

    @Column(name = "small_image_url", length = 2000)
    private String smallImageUrl;

    @Column(name = "medium_image_url", length = 2000)
    private String mediumImageUrl;

    @Column(name = "large_image_url", length = 2000)
    private String largeImageUrl;

    @Column(name = "is_virtual", length = 1)
    private String isVirtual;

    @Column(name = "is_variant", length = 1)
    private String isVariant;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

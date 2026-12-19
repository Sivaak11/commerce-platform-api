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
@Table(name = "product_price", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class ProductPrice implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "currency", length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "list_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal listPrice;

    @Column(name = "unit_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "price_source", length = 60)
    private String priceSource;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

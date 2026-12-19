package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class OrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "order_item_id", length = 80, nullable = false)
    private String orderItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "variant_product_id", length = 40)
    private String variantProductId;

    @Column(name = "sku_code", length = 160)
    private String skuCode;

    @Column(name = "product_name", length = 300, nullable = false)
    private String productName;

    @Column(name = "brand_name", length = 160)
    private String brandName;

    @Column(name = "color", length = 100)
    private String color;

    @Column(name = "size", length = 60)
    private String size;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "line_total", precision = 18, scale = 2, nullable = false)
    private BigDecimal lineTotal;
}

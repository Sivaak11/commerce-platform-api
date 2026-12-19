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
import java.time.OffsetDateTime;

@Entity
@Table(name = "shopping_cart_item", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class ShoppingCartItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "cart_item_id", length = 80, nullable = false)
    private String cartItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private ShoppingCart cart;

    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "variant_product_id", length = 40)
    private String variantProductId;

    @Column(name = "color", length = 100)
    private String color;

    @Column(name = "size", length = 60)
    private String size;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", precision = 18, scale = 2, nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

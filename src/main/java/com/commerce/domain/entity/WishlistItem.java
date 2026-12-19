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
@Table(name = "wishlist_item", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class WishlistItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "wishlist_item_id", length = 80, nullable = false)
    private String wishlistItemId;

    @Column(name = "user_login_id", length = 255, nullable = false)
    private String userLoginId;

    @Column(name = "party_id", length = 40, nullable = false)
    private String partyId;

    @Column(name = "product_id", length = 40, nullable = false)
    private String productId;

    @Column(name = "variant_product_id", length = 40)
    private String variantProductId;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;
}

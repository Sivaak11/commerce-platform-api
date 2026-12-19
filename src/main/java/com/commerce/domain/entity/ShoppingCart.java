package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.OrderBy;
import javax.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "shopping_cart", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class ShoppingCart implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "cart_id", length = 120, nullable = false)
    private String cartId;

    @Column(name = "owner_type", length = 20, nullable = false)
    private String ownerType;

    @Column(name = "user_login_id", length = 255)
    private String userLoginId;

    @Column(name = "guest_session_id", length = 120)
    private String guestSessionId;

    @Column(name = "currency", length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;

    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdStamp ASC, cartItemId ASC")
    private List<ShoppingCartItem> items = new ArrayList<>();
}

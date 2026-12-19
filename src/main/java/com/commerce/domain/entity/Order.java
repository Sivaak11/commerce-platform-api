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
import javax.persistence.Version;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "order_id", length = 60, nullable = false)
    private String orderId;

    @Column(name = "user_login_id", length = 255, nullable = false)
    private String userLoginId;

    @Column(name = "party_id", length = 40, nullable = false)
    private String partyId;

    @Column(name = "status", length = 40, nullable = false)
    private String status;

    @Column(name = "payment_method", length = 40, nullable = false)
    private String paymentMethod;

    @Column(name = "payment_status", length = 40, nullable = false)
    private String paymentStatus;

    @Column(name = "currency", length = 10, nullable = false)
    private String currency = "INR";

    @Column(name = "subtotal", precision = 18, scale = 2, nullable = false)
    private BigDecimal subtotal;

    @Column(name = "tax_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal taxAmount;

    @Column(name = "shipping_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal shippingAmount;

    @Column(name = "total_amount", precision = 18, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "shipping_name", length = 160, nullable = false)
    private String shippingName;

    @Column(name = "shipping_email", length = 255, nullable = false)
    private String shippingEmail;

    @Column(name = "shipping_phone", length = 40, nullable = false)
    private String shippingPhone;

    @Column(name = "shipping_address_line1", length = 255, nullable = false)
    private String shippingAddressLine1;

    @Column(name = "shipping_address_line2", length = 255)
    private String shippingAddressLine2;

    @Column(name = "shipping_city", length = 100, nullable = false)
    private String shippingCity;

    @Column(name = "shipping_state", length = 100, nullable = false)
    private String shippingState;

    @Column(name = "shipping_postal_code", length = 20, nullable = false)
    private String shippingPostalCode;

    @Column(name = "shipping_country", length = 80, nullable = false)
    private String shippingCountry = "India";

    @Column(name = "razorpay_order_id", length = 80)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 80)
    private String razorpayPaymentId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orderItemId ASC")
    private List<OrderItem> items = new ArrayList<>();

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }
}

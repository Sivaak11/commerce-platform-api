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
@Table(name = "razor_pay_payment_details", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class RazorPayPaymentDetails implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "order_id", length = 60, nullable = false)
    private String orderId;

    @Column(name = "razor_pay_order_id", length = 60)
    private String razorPayOrderId;

    @Column(name = "razor_pay_payment_id", length = 60)
    private String razorPayPaymentId;

    @Column(name = "order_amount", precision = 18, scale = 2)
    private BigDecimal orderAmount;

    @Column(name = "currency", length = 60)
    private String currency;

    @Column(name = "status", length = 60)
    private String status;

    @Column(name = "payment_method", length = 60)
    private String paymentMethod;

    @Column(name = "international", length = 60)
    private String international;

    @Column(name = "is_captured", length = 60)
    private String isCaptured;

    @Column(name = "email_id", length = 255)
    private String emailId;

    @Column(name = "contact_number", length = 60)
    private String contactNumber;

    @Column(name = "payment_time")
    private OffsetDateTime paymentTime;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;
}

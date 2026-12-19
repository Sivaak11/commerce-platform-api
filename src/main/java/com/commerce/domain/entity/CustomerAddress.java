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
@Table(name = "customer_address", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class CustomerAddress implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "address_id", length = 60, nullable = false)
    private String addressId;

    @Column(name = "party_id", length = 40, nullable = false)
    private String partyId;

    @Column(name = "label", length = 60)
    private String label;

    @Column(name = "full_name", length = 160, nullable = false)
    private String fullName;

    @Column(name = "phone", length = 40, nullable = false)
    private String phone;

    @Column(name = "address_line1", length = 255, nullable = false)
    private String addressLine1;

    @Column(name = "address_line2", length = 255)
    private String addressLine2;

    @Column(name = "city", length = 100, nullable = false)
    private String city;

    @Column(name = "state", length = 100, nullable = false)
    private String state;

    @Column(name = "postal_code", length = 20, nullable = false)
    private String postalCode;

    @Column(name = "country", length = 80, nullable = false)
    private String country = "India";

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress = false;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

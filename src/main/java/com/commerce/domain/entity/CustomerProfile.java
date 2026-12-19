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
@Table(name = "customer_profile", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class CustomerProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "party_id", length = 40, nullable = false)
    private String partyId;

    @Column(name = "user_login_id", length = 255, nullable = false, unique = true)
    private String userLoginId;

    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(name = "email", length = 255, nullable = false)
    private String email;

    @Column(name = "phone", length = 40)
    private String phone;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

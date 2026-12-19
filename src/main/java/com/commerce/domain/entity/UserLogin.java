package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "user_login", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class UserLogin implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "user_login_id", length = 255, nullable = false)
    private String userLoginId;

    @Column(name = "current_password", length = 255)
    private String currentPassword;

    @Column(name = "password_hint", length = 255)
    private String passwordHint;

    @Column(name = "is_system", length = 1)
    private String isSystem;

    @Column(name = "enabled", length = 1)
    private String enabled;

    @Column(name = "has_logged_out", length = 1)
    private String hasLoggedOut;

    @Column(name = "party_id", length = 40)
    private String partyId;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

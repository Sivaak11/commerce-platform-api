package com.commerce.domain.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "party", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class Party implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "party_id", length = 40, nullable = false)
    private String partyId;

    @Column(name = "party_type_id", length = 40)
    private String partyTypeId;

    @Column(name = "external_id", length = 40)
    private String externalId;

    @Column(name = "preferred_currency_uom_id", length = 40)
    private String preferredCurrencyUomId;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "status_id", length = 40)
    private String statusId;

    @Column(name = "created_by_user_login", length = 255)
    private String createdByUserLogin;

    @Column(name = "last_modified_by_user_login", length = 255)
    private String lastModifiedByUserLogin;

    @Column(name = "created_stamp")
    private OffsetDateTime createdStamp;

    @Column(name = "last_updated_stamp")
    private OffsetDateTime lastUpdatedStamp;
}

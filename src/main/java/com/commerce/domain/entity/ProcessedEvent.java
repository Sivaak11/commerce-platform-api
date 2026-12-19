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
@Table(name = "processed_events", schema = "main_schema")
@Getter
@Setter
@NoArgsConstructor
public class ProcessedEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "event_id", length = 120, nullable = false)
    private String eventId;

    @Column(name = "event_type", length = 80, nullable = false)
    private String eventType;

    @Column(name = "processed_at")
    private OffsetDateTime processedAt;
}

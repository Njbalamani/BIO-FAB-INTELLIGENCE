package com.biofab.domain.entity;

import com.biofab.domain.enums.ProductionLineStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "production_lines", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class ProductionLine extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facility_id", nullable = false)
    private Facility facility;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ProductionLineStatus status = ProductionLineStatus.IDLE;

    @Column(name = "capacity_units_per_day")
    private Integer capacityUnitsPerDay;

    @Column(length = 500)
    private String description;

    @Column(name = "schedule_notes", length = 1000)
    private String scheduleNotes;
}

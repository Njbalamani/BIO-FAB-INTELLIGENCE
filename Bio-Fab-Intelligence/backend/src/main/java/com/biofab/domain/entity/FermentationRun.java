package com.biofab.domain.entity;

import com.biofab.domain.enums.FermentationStatus;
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

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "fermentation_runs", uniqueConstraints = @UniqueConstraint(columnNames = "run_code"))
public class FermentationRun extends BaseEntity {

    @Column(name = "run_code", nullable = false, length = 64)
    private String runCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id", nullable = false)
    private Bioreactor bioreactor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FermentationStatus status = FermentationStatus.PLANNED;

    @Column(name = "organism", length = 128)
    private String organism;

    @Column(name = "medium", length = 128)
    private String medium;

    @Column(name = "target_product", length = 128)
    private String targetProduct;

    @Column(name = "planned_duration_hours")
    private Double plannedDurationHours;

    @Column(name = "start_time")
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "inoculation_time")
    private Instant inoculationTime;

    @Column(name = "harvest_time")
    private Instant harvestTime;

    @Column(name = "initial_volume_liters")
    private Double initialVolumeLiters;

    @Column(name = "notes", length = 1000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id")
    private User operator;
}

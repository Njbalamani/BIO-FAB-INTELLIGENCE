package com.biofab.domain.entity;

import com.biofab.domain.enums.BatchStatus;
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
@Table(name = "production_batches", uniqueConstraints = @UniqueConstraint(columnNames = "batch_code"))
public class ProductionBatch extends BaseEntity {

    @Column(name = "batch_code", nullable = false, length = 64)
    private String batchCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private BatchStatus status = BatchStatus.PLANNED;

    @Column(name = "product_name", length = 128)
    private String productName;

    @Column(name = "planned_quantity")
    private Double plannedQuantity;

    @Column(name = "actual_quantity")
    private Double actualQuantity;

    @Column(length = 32)
    private String unit;

    @Column(name = "yield_percent")
    private Double yieldPercent;

    @Column(name = "release_date")
    private Instant releaseDate;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @Column(length = 1000)
    private String notes;
}

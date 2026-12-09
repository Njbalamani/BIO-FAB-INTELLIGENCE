package com.biofab.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "production_metrics", indexes = {
        @Index(name = "idx_metric_date", columnList = "metric_date"),
        @Index(name = "idx_metric_facility", columnList = "facility_id")
})
public class ProductionMetric extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facility_id")
    private Facility facility;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    @Column(name = "metric_date", nullable = false)
    private LocalDate metricDate;

    @Column(name = "batches_started")
    private Integer batchesStarted = 0;

    @Column(name = "batches_completed")
    private Integer batchesCompleted = 0;

    @Column(name = "batches_rejected")
    private Integer batchesRejected = 0;

    @Column(name = "average_yield_percent")
    private Double averageYieldPercent;

    @Column(name = "total_output")
    private Double totalOutput;

    @Column(name = "output_unit", length = 32)
    private String outputUnit;

    @Column(name = "avg_cycle_time_hours")
    private Double avgCycleTimeHours;

    @Column(name = "recorded_at")
    private Instant recordedAt = Instant.now();
}

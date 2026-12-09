package com.biofab.domain.entity;

import com.biofab.domain.enums.QualityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "quality_measurements", indexes = {
        @Index(name = "idx_quality_batch", columnList = "production_batch_id"),
        @Index(name = "idx_quality_time", columnList = "measured_at")
})
public class QualityMeasurement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch productionBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @Column(nullable = false, length = 128)
    private String parameter;

    @Column(name = "measured_value", nullable = false)
    private Double measuredValue;

    @Column(name = "target_value")
    private Double targetValue;

    @Column(name = "lower_limit")
    private Double lowerLimit;

    @Column(name = "upper_limit")
    private Double upperLimit;

    @Column(length = 32)
    private String unit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QualityStatus status = QualityStatus.PASS;

    @Column(name = "measured_at", nullable = false)
    private Instant measuredAt = Instant.now();

    @Column(name = "measured_by", length = 128)
    private String measuredBy;

    @Column(length = 500)
    private String notes;
}

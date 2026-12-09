package com.biofab.domain.entity;

import com.biofab.domain.enums.DeviationSeverity;
import com.biofab.domain.enums.DeviationStatus;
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
@Table(name = "process_deviations", indexes = {
        @Index(name = "idx_deviation_status", columnList = "status"),
        @Index(name = "idx_deviation_time", columnList = "detected_at")
})
public class ProcessDeviation extends BaseEntity {

    @Column(name = "deviation_code", nullable = false, length = 64)
    private String deviationCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch productionBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id")
    private Bioreactor bioreactor;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "parameter_name", length = 128)
    private String parameterName;

    @Column(name = "observed_value")
    private Double observedValue;

    @Column(name = "expected_value")
    private Double expectedValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DeviationSeverity severity = DeviationSeverity.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DeviationStatus status = DeviationStatus.OPEN;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt = Instant.now();

    @Column(name = "detected_by", length = 128)
    private String detectedBy = "SYSTEM";

    @Column(name = "corrective_action", length = 2000)
    private String correctiveAction;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by", length = 128)
    private String resolvedBy;

    @Column(name = "ai_confidence")
    private Double aiConfidence;
}

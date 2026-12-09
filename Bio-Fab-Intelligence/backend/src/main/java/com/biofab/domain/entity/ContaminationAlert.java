package com.biofab.domain.entity;

import com.biofab.domain.enums.DeviationSeverity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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
@Table(name = "contamination_alerts")
public class ContaminationAlert extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id")
    private Bioreactor bioreactor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DeviationSeverity severity = DeviationSeverity.HIGH;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt = Instant.now();

    @Column(name = "detection_method", length = 128)
    private String detectionMethod;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean acknowledged = false;

    @Column(name = "acknowledged_by", length = 128)
    private String acknowledgedBy;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;
}

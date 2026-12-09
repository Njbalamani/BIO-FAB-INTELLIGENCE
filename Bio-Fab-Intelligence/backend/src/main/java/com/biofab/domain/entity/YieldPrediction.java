package com.biofab.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "yield_predictions")
public class YieldPrediction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch productionBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @Column(name = "predicted_yield", nullable = false)
    private Double predictedYield;

    @Column(name = "predicted_yield_percent")
    private Double predictedYieldPercent;

    @Column(name = "confidence_lower")
    private Double confidenceLower;

    @Column(name = "confidence_upper")
    private Double confidenceUpper;

    @Column(name = "model_version", length = 64)
    private String modelVersion;

    @Column(name = "model_name", length = 64)
    private String modelName;

    @Column(name = "explanation_json", columnDefinition = "text")
    private String explanationJson;

    @Column(name = "predicted_at", nullable = false)
    private Instant predictedAt = Instant.now();

    @Column(name = "horizon_hours")
    private Double horizonHours;
}

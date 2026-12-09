package com.biofab.domain.entity;

import com.biofab.domain.enums.ParameterType;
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

/**
 * Time-series table. In production this maps to a TimescaleDB hypertable
 * partitioned on recorded_at.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "process_readings", indexes = {
        @Index(name = "idx_reading_bioreactor_time", columnList = "bioreactor_id, recorded_at"),
        @Index(name = "idx_reading_fermentation_time", columnList = "fermentation_run_id, recorded_at"),
        @Index(name = "idx_reading_time", columnList = "recorded_at")
})
public class ProcessReading extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id", nullable = false)
    private Bioreactor bioreactor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, length = 32)
    private ParameterType parameterType;

    @Column(name = "reading_value", nullable = false)
    private Double value;

    @Column(length = 32)
    private String unit;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    @Column(name = "is_anomaly")
    private Boolean anomaly = false;

    @Column(name = "sensor_tag", length = 64)
    private String sensorTag;
}

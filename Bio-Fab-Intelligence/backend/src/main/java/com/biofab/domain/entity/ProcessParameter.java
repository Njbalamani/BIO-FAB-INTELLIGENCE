package com.biofab.domain.entity;

import com.biofab.domain.enums.ParameterType;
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

/**
 * Defines target/limits for a parameter in the context of a fermentation run.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "process_parameters")
public class ProcessParameter extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id", nullable = false)
    private FermentationRun fermentationRun;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, length = 32)
    private ParameterType parameterType;

    @Column(length = 64)
    private String label;

    @Column(name = "target_value")
    private Double targetValue;

    @Column(name = "min_value")
    private Double minValue;

    @Column(name = "max_value")
    private Double maxValue;

    @Column(length = 32)
    private String unit;

    @Column(name = "control_mode", length = 32)
    private String controlMode = "AUTOMATIC";
}

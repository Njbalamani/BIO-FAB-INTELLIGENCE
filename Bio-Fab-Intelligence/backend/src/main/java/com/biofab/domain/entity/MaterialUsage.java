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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "material_usages", indexes = {
        @Index(name = "idx_usage_batch", columnList = "production_batch_id"),
        @Index(name = "idx_usage_material", columnList = "raw_material_id")
})
public class MaterialUsage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raw_material_id", nullable = false)
    private RawMaterial rawMaterial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_batch_id")
    private ProductionBatch productionBatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fermentation_run_id")
    private FermentationRun fermentationRun;

    @Column(nullable = false)
    private Double quantity;

    @Column(length = 32)
    private String unit;

    @Column(name = "used_at", nullable = false)
    private Instant usedAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "used_by")
    private User usedBy;

    @Column(length = 500)
    private String notes;
}

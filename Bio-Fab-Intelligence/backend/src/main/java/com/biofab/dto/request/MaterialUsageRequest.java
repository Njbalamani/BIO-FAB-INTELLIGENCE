package com.biofab.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class MaterialUsageRequest {
    @NotNull
    private Long rawMaterialId;

    private Long productionBatchId;
    private Long fermentationRunId;

    @NotNull
    @Positive
    private Double quantity;

    private String unit;
    private String notes;
}

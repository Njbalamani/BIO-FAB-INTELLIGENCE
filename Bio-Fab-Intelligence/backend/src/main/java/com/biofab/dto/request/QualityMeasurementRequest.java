package com.biofab.dto.request;

import com.biofab.domain.enums.QualityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class QualityMeasurementRequest {
    private Long productionBatchId;
    private Long fermentationRunId;

    @NotBlank
    private String parameter;

    @NotNull
    private Double measuredValue;

    private Double targetValue;
    private Double lowerLimit;
    private Double upperLimit;
    private String unit;
    private QualityStatus status;
    private String measuredBy;
    private String notes;
}

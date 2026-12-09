package com.biofab.dto.request;

import com.biofab.domain.enums.ParameterType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProcessParameterRequest {
    @NotNull
    private Long fermentationRunId;

    @NotNull
    private ParameterType parameterType;

    private String label;
    private Double targetValue;
    private Double minValue;
    private Double maxValue;
    private String unit;
    private String controlMode;
}

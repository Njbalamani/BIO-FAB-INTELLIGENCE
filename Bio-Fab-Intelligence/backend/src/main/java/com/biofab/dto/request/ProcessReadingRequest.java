package com.biofab.dto.request;

import com.biofab.domain.enums.ParameterType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProcessReadingRequest {
    private Long bioreactorId;
    private Long fermentationRunId;

    @NotNull
    private ParameterType parameterType;

    @NotNull
    private Double value;

    private String unit;
    private String sensorTag;
}

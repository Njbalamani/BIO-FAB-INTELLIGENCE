package com.biofab.dto.request;

import com.biofab.domain.enums.DeviationSeverity;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ContaminationAlertRequest {
    private Long bioreactorId;
    private Long fermentationRunId;

    @NotNull
    private DeviationSeverity severity;

    private String detectionMethod;
    private Double confidenceScore;
    private String description;
}

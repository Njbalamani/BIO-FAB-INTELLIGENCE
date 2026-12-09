package com.biofab.dto.request;

import com.biofab.domain.enums.DeviationSeverity;
import com.biofab.domain.enums.DeviationStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviationRequest {
    private String deviationCode;
    private Long fermentationRunId;
    private Long productionBatchId;
    private Long bioreactorId;

    @NotBlank
    private String title;

    private String description;
    private String parameterName;
    private Double observedValue;
    private Double expectedValue;
    private DeviationSeverity severity;
    private DeviationStatus status;
    private String correctiveAction;
    private String detectedBy;
}

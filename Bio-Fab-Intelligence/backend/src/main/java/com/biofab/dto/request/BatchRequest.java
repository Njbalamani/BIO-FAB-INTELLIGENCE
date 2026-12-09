package com.biofab.dto.request;

import com.biofab.domain.enums.BatchStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

@Data
public class BatchRequest {
    @NotBlank
    private String batchCode;

    private Long fermentationRunId;
    private Long productionLineId;
    private BatchStatus status;
    private String productName;
    private Double plannedQuantity;
    private Double actualQuantity;
    private String unit;
    private Double yieldPercent;
    private Instant startedAt;
    private Instant completedAt;
    private String notes;
}

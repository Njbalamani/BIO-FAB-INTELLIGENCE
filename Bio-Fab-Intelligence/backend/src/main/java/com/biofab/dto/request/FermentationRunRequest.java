package com.biofab.dto.request;

import com.biofab.domain.enums.FermentationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class FermentationRunRequest {
    @NotBlank
    private String runCode;

    @NotNull
    private Long bioreactorId;

    private FermentationStatus status;
    private String organism;
    private String medium;
    private String targetProduct;
    private Double plannedDurationHours;
    private Instant startTime;
    private Double initialVolumeLiters;
    private String notes;
}

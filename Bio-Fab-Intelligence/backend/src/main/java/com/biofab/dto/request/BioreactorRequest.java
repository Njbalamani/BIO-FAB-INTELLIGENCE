package com.biofab.dto.request;

import com.biofab.domain.enums.BioreactorStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Instant;

@Data
public class BioreactorRequest {
    @NotBlank
    private String code;

    @NotBlank
    private String name;

    @NotNull
    private Long productionLineId;

    private BioreactorStatus status;

    @NotNull
    @Positive
    private Double capacityLiters;

    private String model;
    private String manufacturer;
    private Instant installDate;
    private String serialNumber;
}

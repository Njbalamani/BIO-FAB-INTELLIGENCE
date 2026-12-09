package com.biofab.dto.request;

import com.biofab.domain.enums.FacilityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class FacilityRequest {
    @NotBlank
    @Size(max = 64)
    private String code;

    @NotBlank
    @Size(max = 128)
    private String name;

    private String location;
    private String country;
    private FacilityStatus status;
    private Double productionCapacityLiters;
    private String contactEmail;
    private String description;
}

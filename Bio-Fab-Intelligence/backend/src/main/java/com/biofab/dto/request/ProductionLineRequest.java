package com.biofab.dto.request;

import com.biofab.domain.enums.ProductionLineStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ProductionLineRequest {
    @NotBlank
    private String code;

    @NotBlank
    private String name;

    @NotNull
    private Long facilityId;

    private ProductionLineStatus status;
    private Integer capacityUnitsPerDay;
    private String description;
    private String scheduleNotes;
}

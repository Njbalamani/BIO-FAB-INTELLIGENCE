package com.biofab.dto.request;

import com.biofab.domain.enums.EquipmentStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

@Data
public class EquipmentRequest {
    @NotBlank
    private String assetTag;

    @NotBlank
    private String name;

    private String category;
    private Long facilityId;
    private Long bioreactorId;
    private EquipmentStatus status;
    private String manufacturer;
    private String model;
    private String serialNumber;
    private Instant installDate;
    private Double healthScore;
    private Instant nextMaintenanceDate;
    private Double operatingHours;
}

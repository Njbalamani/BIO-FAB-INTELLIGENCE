package com.biofab.dto.request;

import com.biofab.domain.enums.MaintenanceStatus;
import com.biofab.domain.enums.MaintenanceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class MaintenanceRequest {
    @NotNull
    private Long equipmentId;

    private MaintenanceType type;
    private MaintenanceStatus status;

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private Instant scheduledDate;

    private Instant completedDate;
    private String performedBy;
    private Double cost;
    private String incidentReport;
    private Double downtimeHours;
}

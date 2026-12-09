package com.biofab.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.Instant;

@Data
public class MaterialRequest {
    @NotBlank
    private String materialCode;

    @NotBlank
    private String name;

    private String category;
    private String unit;
    private Double quantityOnHand;
    private Double reorderLevel;
    private String lotNumber;
    private String supplier;
    private Instant expiryDate;
    private String storageConditions;
    private Double unitCost;
}

package com.biofab.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "raw_materials", uniqueConstraints = @UniqueConstraint(columnNames = "material_code"))
public class RawMaterial extends BaseEntity {

    @Column(name = "material_code", nullable = false, length = 64)
    private String materialCode;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 64)
    private String category;

    @Column(nullable = false, length = 32)
    private String unit;

    @Column(name = "quantity_on_hand", nullable = false)
    private Double quantityOnHand = 0.0;

    @Column(name = "reorder_level")
    private Double reorderLevel;

    @Column(name = "lot_number", length = 64)
    private String lotNumber;

    @Column(length = 128)
    private String supplier;

    @Column(name = "expiry_date")
    private java.time.Instant expiryDate;

    @Column(name = "storage_conditions", length = 255)
    private String storageConditions;

    @Column(name = "unit_cost")
    private Double unitCost;
}

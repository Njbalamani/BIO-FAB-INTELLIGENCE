package com.biofab.domain.entity;

import com.biofab.domain.enums.EquipmentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "equipment", uniqueConstraints = @UniqueConstraint(columnNames = "asset_tag"))
public class Equipment extends BaseEntity {

    @Column(name = "asset_tag", nullable = false, length = 64)
    private String assetTag;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 64)
    private String category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "facility_id")
    private Facility facility;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id")
    private Bioreactor bioreactor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EquipmentStatus status = EquipmentStatus.OPERATIONAL;

    @Column(length = 64)
    private String manufacturer;

    @Column(length = 64)
    private String model;

    @Column(name = "serial_number", length = 64)
    private String serialNumber;

    @Column(name = "install_date")
    private Instant installDate;

    @Column(name = "health_score")
    private Double healthScore = 100.0;

    @Column(name = "last_maintenance_date")
    private Instant lastMaintenanceDate;

    @Column(name = "next_maintenance_date")
    private Instant nextMaintenanceDate;

    @Column(name = "operating_hours")
    private Double operatingHours = 0.0;
}

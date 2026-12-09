package com.biofab.domain.entity;

import com.biofab.domain.enums.BioreactorStatus;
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
@Table(name = "bioreactors", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Bioreactor extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private BioreactorStatus status = BioreactorStatus.OFFLINE;

    @Column(name = "capacity_liters", nullable = false)
    private Double capacityLiters;

    @Column(length = 64)
    private String model;

    @Column(length = 64)
    private String manufacturer;

    @Column(name = "install_date")
    private Instant installDate;

    @Column(name = "last_calibration_date")
    private Instant lastCalibrationDate;

    @Column(name = "total_run_hours")
    private Double totalRunHours = 0.0;

    @Column(name = "serial_number", length = 64)
    private String serialNumber;
}

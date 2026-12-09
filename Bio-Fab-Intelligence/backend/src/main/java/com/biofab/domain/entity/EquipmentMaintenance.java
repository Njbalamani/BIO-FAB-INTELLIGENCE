package com.biofab.domain.entity;

import com.biofab.domain.enums.MaintenanceStatus;
import com.biofab.domain.enums.MaintenanceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "equipment_maintenance", indexes = {
        @Index(name = "idx_maint_equipment", columnList = "equipment_id"),
        @Index(name = "idx_maint_status", columnList = "status")
})
public class EquipmentMaintenance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MaintenanceType type = MaintenanceType.PREVENTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MaintenanceStatus status = MaintenanceStatus.SCHEDULED;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "scheduled_date", nullable = false)
    private Instant scheduledDate;

    @Column(name = "completed_date")
    private Instant completedDate;

    @Column(name = "performed_by", length = 128)
    private String performedBy;

    @Column(name = "cost")
    private Double cost;

    @Column(name = "incident_report", length = 2000)
    private String incidentReport;

    @Column(name = "downtime_hours")
    private Double downtimeHours;
}

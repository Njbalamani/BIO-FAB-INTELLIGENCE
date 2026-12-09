package com.biofab.repository;

import com.biofab.domain.entity.EquipmentMaintenance;
import com.biofab.domain.enums.MaintenanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipmentMaintenanceRepository extends JpaRepository<EquipmentMaintenance, Long> {
    List<EquipmentMaintenance> findByEquipmentId(Long equipmentId);
    List<EquipmentMaintenance> findByStatus(MaintenanceStatus status);
    List<EquipmentMaintenance> findByEquipmentIdOrderByScheduledDateDesc(Long equipmentId);
}

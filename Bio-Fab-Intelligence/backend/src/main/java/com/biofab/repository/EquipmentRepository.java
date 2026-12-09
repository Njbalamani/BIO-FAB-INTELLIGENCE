package com.biofab.repository;

import com.biofab.domain.entity.Equipment;
import com.biofab.domain.enums.EquipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    Optional<Equipment> findByAssetTag(String assetTag);
    boolean existsByAssetTag(String assetTag);
    List<Equipment> findByStatus(EquipmentStatus status);
    List<Equipment> findByFacilityId(Long facilityId);
    long countByStatus(EquipmentStatus status);
}

package com.biofab.repository;

import com.biofab.domain.entity.MaterialUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialUsageRepository extends JpaRepository<MaterialUsage, Long> {
    List<MaterialUsage> findByProductionBatchId(Long batchId);
    List<MaterialUsage> findByRawMaterialId(Long materialId);
}

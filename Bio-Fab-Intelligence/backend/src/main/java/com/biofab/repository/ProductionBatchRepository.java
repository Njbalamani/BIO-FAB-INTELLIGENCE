package com.biofab.repository;

import com.biofab.domain.entity.ProductionBatch;
import com.biofab.domain.enums.BatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {
    Optional<ProductionBatch> findByBatchCode(String batchCode);
    boolean existsByBatchCode(String batchCode);
    Page<ProductionBatch> findByStatus(BatchStatus status, Pageable pageable);
    long countByStatus(BatchStatus status);
}

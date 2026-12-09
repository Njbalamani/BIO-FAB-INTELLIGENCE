package com.biofab.repository;

import com.biofab.domain.entity.ProcessDeviation;
import com.biofab.domain.enums.DeviationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcessDeviationRepository extends JpaRepository<ProcessDeviation, Long> {
    Page<ProcessDeviation> findByStatus(DeviationStatus status, Pageable pageable);
    long countByStatus(DeviationStatus status);
    long countByStatusIn(List<DeviationStatus> statuses);
    List<ProcessDeviation> findByProductionBatchId(Long batchId);
    List<ProcessDeviation> findByFermentationRunId(Long runId);
}

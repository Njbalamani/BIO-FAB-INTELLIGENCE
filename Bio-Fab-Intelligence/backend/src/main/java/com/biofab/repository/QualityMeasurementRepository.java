package com.biofab.repository;

import com.biofab.domain.entity.QualityMeasurement;
import com.biofab.domain.enums.QualityStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface QualityMeasurementRepository extends JpaRepository<QualityMeasurement, Long> {
    List<QualityMeasurement> findByProductionBatchId(Long batchId);
    List<QualityMeasurement> findByFermentationRunId(Long runId);
    List<QualityMeasurement> findByStatus(QualityStatus status);
    List<QualityMeasurement> findByMeasuredAtAfterOrderByMeasuredAtAsc(Instant after);
    long countByStatus(QualityStatus status);
}

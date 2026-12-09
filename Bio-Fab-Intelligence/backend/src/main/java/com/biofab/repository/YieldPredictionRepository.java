package com.biofab.repository;

import com.biofab.domain.entity.YieldPrediction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface YieldPredictionRepository extends JpaRepository<YieldPrediction, Long> {
    List<YieldPrediction> findByProductionBatchId(Long batchId);
    List<YieldPrediction> findByFermentationRunId(Long runId);
    List<YieldPrediction> findTop20ByOrderByPredictedAtDesc();
}

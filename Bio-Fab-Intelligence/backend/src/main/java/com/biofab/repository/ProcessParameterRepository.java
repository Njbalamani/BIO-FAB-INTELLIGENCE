package com.biofab.repository;

import com.biofab.domain.entity.ProcessParameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcessParameterRepository extends JpaRepository<ProcessParameter, Long> {
    List<ProcessParameter> findByFermentationRunId(Long fermentationRunId);
}

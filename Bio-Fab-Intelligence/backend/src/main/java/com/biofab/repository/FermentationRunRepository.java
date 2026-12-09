package com.biofab.repository;

import com.biofab.domain.entity.FermentationRun;
import com.biofab.domain.enums.FermentationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FermentationRunRepository extends JpaRepository<FermentationRun, Long> {
    Optional<FermentationRun> findByRunCode(String runCode);
    boolean existsByRunCode(String runCode);
    List<FermentationRun> findByBioreactorId(Long bioreactorId);
    Page<FermentationRun> findByStatus(FermentationStatus status, Pageable pageable);
    long countByStatus(FermentationStatus status);
    long countByStatusIn(List<FermentationStatus> statuses);
}

package com.biofab.repository;

import com.biofab.domain.entity.ContaminationAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContaminationAlertRepository extends JpaRepository<ContaminationAlert, Long> {
    List<ContaminationAlert> findByAcknowledgedFalse();
    long countByAcknowledgedFalse();
}

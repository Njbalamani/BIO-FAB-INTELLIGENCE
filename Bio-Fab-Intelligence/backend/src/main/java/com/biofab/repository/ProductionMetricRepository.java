package com.biofab.repository;

import com.biofab.domain.entity.ProductionMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ProductionMetricRepository extends JpaRepository<ProductionMetric, Long> {
    List<ProductionMetric> findByFacilityIdAndMetricDateBetween(Long facilityId, LocalDate from, LocalDate to);
    List<ProductionMetric> findByMetricDateBetweenOrderByMetricDateAsc(LocalDate from, LocalDate to);
}

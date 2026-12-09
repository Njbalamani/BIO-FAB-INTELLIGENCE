package com.biofab.repository;

import com.biofab.domain.entity.ProductionLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductionLineRepository extends JpaRepository<ProductionLine, Long> {
    Optional<ProductionLine> findByCode(String code);
    boolean existsByCode(String code);
    List<ProductionLine> findByFacilityId(Long facilityId);
}

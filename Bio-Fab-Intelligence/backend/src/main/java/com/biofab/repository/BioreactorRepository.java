package com.biofab.repository;

import com.biofab.domain.entity.Bioreactor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BioreactorRepository extends JpaRepository<Bioreactor, Long> {
    Optional<Bioreactor> findByCode(String code);
    boolean existsByCode(String code);
    List<Bioreactor> findByProductionLineId(Long productionLineId);
    long countByStatus(com.biofab.domain.enums.BioreactorStatus status);
}

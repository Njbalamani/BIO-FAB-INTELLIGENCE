package com.biofab.repository;

import com.biofab.domain.entity.RawMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RawMaterialRepository extends JpaRepository<RawMaterial, Long> {
    Optional<RawMaterial> findByMaterialCode(String materialCode);
    boolean existsByMaterialCode(String materialCode);

    @Query("select m from RawMaterial m where m.quantityOnHand <= m.reorderLevel")
    List<RawMaterial> findLowStock();
}

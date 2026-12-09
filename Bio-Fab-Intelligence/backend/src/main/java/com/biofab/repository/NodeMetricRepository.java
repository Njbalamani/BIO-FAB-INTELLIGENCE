package com.biofab.repository;

import com.biofab.domain.entity.NodeMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NodeMetricRepository extends JpaRepository<NodeMetric, Long> {
    List<NodeMetric> findTop500ByOrderByRecordedAtDesc();
    List<NodeMetric> findByNodeIdOrderByRecordedAtDesc(String nodeId);
}

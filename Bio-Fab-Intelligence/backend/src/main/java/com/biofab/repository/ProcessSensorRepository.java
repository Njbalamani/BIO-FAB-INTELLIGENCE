package com.biofab.repository;

import com.biofab.domain.entity.ProcessSensor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProcessSensorRepository extends JpaRepository<ProcessSensor, Long> {
    List<ProcessSensor> findByBioreactorId(Long bioreactorId);
    Optional<ProcessSensor> findBySensorTag(String sensorTag);
}

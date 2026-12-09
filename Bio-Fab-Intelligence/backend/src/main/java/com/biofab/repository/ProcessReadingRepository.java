package com.biofab.repository;

import com.biofab.domain.entity.ProcessReading;
import com.biofab.domain.enums.ParameterType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ProcessReadingRepository extends JpaRepository<ProcessReading, Long> {

    Page<ProcessReading> findByBioreactorIdOrderByRecordedAtDesc(Long bioreactorId, Pageable pageable);

    List<ProcessReading> findByFermentationRunIdOrderByRecordedAtAsc(Long fermentationRunId);

    List<ProcessReading> findByBioreactorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long bioreactorId, Instant from, Instant to);

    List<ProcessReading> findByBioreactorIdAndParameterTypeAndRecordedAtAfterOrderByRecordedAtAsc(
            Long bioreactorId, ParameterType type, Instant after);

    long countByAnomalyTrue();

    @Query("select r from ProcessReading r where r.fermentationRun.id = :runId and r.parameterType = :type order by r.recordedAt asc")
    List<ProcessReading> findRunReadingsByType(@Param("runId") Long runId, @Param("type") ParameterType type);

    @Query("select distinct r.parameterType from ProcessReading r where r.bioreactor.id = :bioreactorId")
    List<ParameterType> findDistinctParameterTypes(@Param("bioreactorId") Long bioreactorId);

    @Query("select avg(r.value) from ProcessReading r where r.bioreactor.id = :bioreactorId and r.parameterType = :type and r.recordedAt > :after")
    Double averageSince(@Param("bioreactorId") Long bioreactorId, @Param("type") ParameterType type, @Param("after") Instant after);
}

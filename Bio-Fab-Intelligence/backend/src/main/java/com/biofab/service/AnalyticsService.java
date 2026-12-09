package com.biofab.service;

import com.biofab.domain.enums.BatchStatus;
import com.biofab.domain.enums.DeviationStatus;
import com.biofab.domain.enums.EquipmentStatus;
import com.biofab.domain.enums.FermentationStatus;
import com.biofab.domain.enums.QualityStatus;
import com.biofab.repository.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final FacilityRepository facilityRepository;
    private final ProductionLineRepository productionLineRepository;
    private final BioreactorRepository bioreactorRepository;
    private final FermentationRunRepository fermentationRunRepository;
    private final ProductionBatchRepository batchRepository;
    private final ProcessDeviationRepository deviationRepository;
    private final ContaminationAlertRepository contaminationAlertRepository;
    private final QualityMeasurementRepository qualityRepository;
    private final EquipmentRepository equipmentRepository;
    private final RawMaterialRepository materialRepository;
    private final ProcessReadingRepository readingRepository;
    private final ProductionMetricRepository metricRepository;

    public AnalyticsService(FacilityRepository facilityRepository, ProductionLineRepository productionLineRepository,
                            BioreactorRepository bioreactorRepository, FermentationRunRepository fermentationRunRepository,
                            ProductionBatchRepository batchRepository, ProcessDeviationRepository deviationRepository,
                            ContaminationAlertRepository contaminationAlertRepository,
                            QualityMeasurementRepository qualityRepository, EquipmentRepository equipmentRepository,
                            RawMaterialRepository materialRepository, ProcessReadingRepository readingRepository,
                            ProductionMetricRepository metricRepository) {
        this.facilityRepository = facilityRepository;
        this.productionLineRepository = productionLineRepository;
        this.bioreactorRepository = bioreactorRepository;
        this.fermentationRunRepository = fermentationRunRepository;
        this.batchRepository = batchRepository;
        this.deviationRepository = deviationRepository;
        this.contaminationAlertRepository = contaminationAlertRepository;
        this.qualityRepository = qualityRepository;
        this.equipmentRepository = equipmentRepository;
        this.materialRepository = materialRepository;
        this.readingRepository = readingRepository;
        this.metricRepository = metricRepository;
    }

    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("facilities", facilityRepository.count());
        m.put("productionLines", productionLineRepository.count());
        m.put("bioreactors", bioreactorRepository.count());
        m.put("bioreactorsRunning", bioreactorRepository.countByStatus(com.biofab.domain.enums.BioreactorStatus.RUNNING));
        m.put("bioreactorsFault", bioreactorRepository.countByStatus(com.biofab.domain.enums.BioreactorStatus.FAULT));
        m.put("activeFermentationRuns", fermentationRunRepository.countByStatusIn(
                List.of(FermentationStatus.RUNNING, FermentationStatus.INOCULATED)));
        m.put("batchesInProgress", batchRepository.countByStatus(BatchStatus.IN_PROGRESS));
        m.put("batchesCompleted", batchRepository.countByStatus(BatchStatus.COMPLETED));
        m.put("batchesRejected", batchRepository.countByStatus(BatchStatus.REJECTED));
        m.put("openDeviations", deviationRepository.countByStatusIn(
                List.of(DeviationStatus.OPEN, DeviationStatus.INVESTIGATING)));
        m.put("contaminationAlerts", contaminationAlertRepository.countByAcknowledgedFalse());
        m.put("qualityPassRate", qualityPassRate());
        m.put("lowStockMaterials", materialRepository.findLowStock().size());
        m.put("equipmentDegraded", equipmentRepository.countByStatus(EquipmentStatus.DEGRADED)
                + equipmentRepository.countByStatus(EquipmentStatus.FAULT));
        m.put("anomalyReadings", readingRepository.countByAnomalyTrue());
        return m;
    }

    private double qualityPassRate() {
        long total = qualityRepository.count();
        if (total == 0) return 0.0;
        long pass = qualityRepository.countByStatus(QualityStatus.PASS);
        return Math.round((pass * 10000.0 / total)) / 100.0;
    }

    public List<Map<String, Object>> productionTrend(int days) {
        LocalDate from = LocalDate.now().minusDays(days - 1L);
        var metrics = metricRepository.findByMetricDateBetweenOrderByMetricDateAsc(from, LocalDate.now());
        List<Map<String, Object>> trend = new ArrayList<>();
        for (var metric : metrics) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", metric.getMetricDate().toString());
            point.put("batchesStarted", metric.getBatchesStarted());
            point.put("batchesCompleted", metric.getBatchesCompleted());
            point.put("batchesRejected", metric.getBatchesRejected());
            point.put("averageYieldPercent", metric.getAverageYieldPercent());
            point.put("totalOutput", metric.getTotalOutput());
            trend.add(point);
        }
        return trend;
    }

    public Map<String, Object> kpis() {
        Map<String, Object> m = new LinkedHashMap<>();
        long totalBatches = batchRepository.count();
        long rejected = batchRepository.countByStatus(BatchStatus.REJECTED);
        m.put("batchSuccessRate", totalBatches == 0 ? 0 :
                Math.round(((totalBatches - rejected) * 10000.0 / totalBatches)) / 100.0);
        m.put("qualityPassRate", qualityPassRate());
        m.put("meanOpenDeviationsPerBioreactor",
                bioreactorRepository.count() == 0 ? 0 :
                        Math.round(deviationRepository.countByStatusIn(
                                List.of(DeviationStatus.OPEN, DeviationStatus.INVESTIGATING)) * 100.0
                                / bioreactorRepository.count()) / 100.0);
        Instant since = Instant.now().minus(24, ChronoUnit.HOURS);
        m.put("readingsLast24h", readingRepository.count());
        m.put("anomalyReadings", readingRepository.countByAnomalyTrue());
        return m;
    }
}

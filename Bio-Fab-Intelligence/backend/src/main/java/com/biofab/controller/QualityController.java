package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.QualityMeasurement;
import com.biofab.domain.enums.QualityStatus;
import com.biofab.dto.request.QualityMeasurementRequest;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProductionBatchRepository;
import com.biofab.repository.QualityMeasurementRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/quality")
public class QualityController {

    private final QualityMeasurementRepository repo;
    private final ProductionBatchRepository batchRepository;
    private final FermentationRunRepository runRepository;
    private final AuditService auditService;

    public QualityController(QualityMeasurementRepository repo, ProductionBatchRepository batchRepository,
                             FermentationRunRepository runRepository, AuditService auditService) {
        this.repo = repo;
        this.batchRepository = batchRepository;
        this.runRepository = runRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<QualityMeasurement>> list(@RequestParam(required = false) Long batchId,
                                                      @RequestParam(required = false) QualityStatus status) {
        if (batchId != null) return ApiResponse.ok(repo.findByProductionBatchId(batchId));
        if (status != null) return ApiResponse.ok(repo.findByStatus(status));
        return ApiResponse.ok(repo.findAll());
    }

    @GetMapping("/trends")
    public ApiResponse<List<QualityMeasurement>> trends(@RequestParam(defaultValue = "30") int days) {
        Instant after = Instant.now().minus(days, ChronoUnit.DAYS);
        return ApiResponse.ok(repo.findByMeasuredAtAfterOrderByMeasuredAtAsc(after));
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", repo.count());
        summary.put("pass", repo.countByStatus(QualityStatus.PASS));
        summary.put("fail", repo.countByStatus(QualityStatus.FAIL));
        summary.put("warning", repo.countByStatus(QualityStatus.WARNING));
        long total = repo.count();
        summary.put("passRate", total == 0 ? 0 : Math.round((repo.countByStatus(QualityStatus.PASS) * 10000.0 / total)) / 100.0);
        return ApiResponse.ok(summary);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR','ANALYST')")
    public ApiResponse<QualityMeasurement> create(@Valid @RequestBody QualityMeasurementRequest req,
                                                  @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        QualityMeasurement q = new QualityMeasurement();
        if (req.getProductionBatchId() != null) {
            q.setProductionBatch(batchRepository.findById(req.getProductionBatchId())
                    .orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", req.getProductionBatchId())));
        }
        if (req.getFermentationRunId() != null) {
            q.setFermentationRun(runRepository.findById(req.getFermentationRunId())
                    .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId())));
        }
        q.setParameter(req.getParameter());
        q.setMeasuredValue(req.getMeasuredValue());
        q.setTargetValue(req.getTargetValue());
        q.setLowerLimit(req.getLowerLimit());
        q.setUpperLimit(req.getUpperLimit());
        q.setUnit(req.getUnit());
        q.setStatus(req.getStatus() != null ? req.getStatus() : evaluate(req));
        q.setMeasuredBy(req.getMeasuredBy() != null ? req.getMeasuredBy() : principal.getUsername());
        q.setNotes(req.getNotes());
        q.setMeasuredAt(Instant.now());
        QualityMeasurement saved = repo.save(q);
        auditService.log(principal.getUsername(), "QUALITY_CREATE", "QualityMeasurement", saved.getId().toString(), req.getParameter());
        return ApiResponse.ok("Quality measurement recorded", saved);
    }

    private QualityStatus evaluate(QualityMeasurementRequest req) {
        if (req.getLowerLimit() != null && req.getMeasuredValue() < req.getLowerLimit()) return QualityStatus.FAIL;
        if (req.getUpperLimit() != null && req.getMeasuredValue() > req.getUpperLimit()) return QualityStatus.FAIL;
        return QualityStatus.PASS;
    }
}

package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.ProcessDeviation;
import com.biofab.domain.enums.DeviationStatus;
import com.biofab.dto.request.DeviationRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProcessDeviationRepository;
import com.biofab.repository.ProductionBatchRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deviations")
public class DeviationController {

    private final ProcessDeviationRepository repo;
    private final BioreactorRepository bioreactorRepository;
    private final FermentationRunRepository runRepository;
    private final ProductionBatchRepository batchRepository;
    private final AuditService auditService;

    public DeviationController(ProcessDeviationRepository repo, BioreactorRepository bioreactorRepository,
                               FermentationRunRepository runRepository, ProductionBatchRepository batchRepository,
                               AuditService auditService) {
        this.repo = repo;
        this.bioreactorRepository = bioreactorRepository;
        this.runRepository = runRepository;
        this.batchRepository = batchRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(required = false) DeviationStatus status,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        if (status != null) {
            return ApiResponse.ok(PageResponse.of(repo.findByStatus(status, PageRequest.of(page, size))));
        }
        return ApiResponse.ok(PageResponse.of(repo.findAll(PageRequest.of(page, size))));
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.ok(Map.of(
                "open", repo.countByStatus(DeviationStatus.OPEN),
                "investigating", repo.countByStatus(DeviationStatus.INVESTIGATING),
                "resolved", repo.countByStatus(DeviationStatus.RESOLVED),
                "closed", repo.countByStatus(DeviationStatus.CLOSED),
                "total", repo.count()
        ));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProcessDeviation> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessDeviation", id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR','ANALYST')")
    public ApiResponse<ProcessDeviation> create(@Valid @RequestBody DeviationRequest req,
                                                @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessDeviation d = new ProcessDeviation();
        d.setDeviationCode(req.getDeviationCode() != null ? req.getDeviationCode()
                : "DEV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        apply(d, req);
        d.setDetectedBy(req.getDetectedBy() != null ? req.getDetectedBy() : principal.getUsername());
        d.setDetectedAt(Instant.now());
        ProcessDeviation saved = repo.save(d);
        auditService.log(principal.getUsername(), "DEVIATION_CREATE", "ProcessDeviation", saved.getId().toString(), saved.getTitle());
        return ApiResponse.ok("Deviation recorded", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR','ANALYST')")
    public ApiResponse<ProcessDeviation> update(@PathVariable Long id, @Valid @RequestBody DeviationRequest req,
                                                @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessDeviation d = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessDeviation", id));
        apply(d, req);
        if (req.getStatus() == DeviationStatus.RESOLVED || req.getStatus() == DeviationStatus.CLOSED) {
            d.setResolvedAt(Instant.now());
            d.setResolvedBy(principal.getUsername());
        }
        ProcessDeviation saved = repo.save(d);
        auditService.log(principal.getUsername(), "DEVIATION_UPDATE", "ProcessDeviation", id.toString(), saved.getTitle());
        return ApiResponse.ok("Deviation updated", saved);
    }

    @PatchMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<ProcessDeviation> resolve(@PathVariable Long id, @RequestParam String correctiveAction,
                                                 @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessDeviation d = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessDeviation", id));
        if (d.getStatus() == DeviationStatus.CLOSED) {
            throw new ApiException("Deviation already closed");
        }
        d.setStatus(DeviationStatus.RESOLVED);
        d.setCorrectiveAction(correctiveAction);
        d.setResolvedAt(Instant.now());
        d.setResolvedBy(principal.getUsername());
        ProcessDeviation saved = repo.save(d);
        auditService.log(principal.getUsername(), "DEVIATION_RESOLVE", "ProcessDeviation", id.toString(), correctiveAction);
        return ApiResponse.ok("Deviation resolved", saved);
    }

    private void apply(ProcessDeviation d, DeviationRequest req) {
        if (req.getBioreactorId() != null) {
            d.setBioreactor(bioreactorRepository.findById(req.getBioreactorId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId())));
        }
        if (req.getFermentationRunId() != null) {
            d.setFermentationRun(runRepository.findById(req.getFermentationRunId())
                    .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId())));
        }
        if (req.getProductionBatchId() != null) {
            d.setProductionBatch(batchRepository.findById(req.getProductionBatchId())
                    .orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", req.getProductionBatchId())));
        }
        d.setTitle(req.getTitle());
        d.setDescription(req.getDescription());
        d.setParameterName(req.getParameterName());
        d.setObservedValue(req.getObservedValue());
        d.setExpectedValue(req.getExpectedValue());
        if (req.getSeverity() != null) d.setSeverity(req.getSeverity());
        if (req.getStatus() != null) d.setStatus(req.getStatus());
        if (req.getCorrectiveAction() != null) d.setCorrectiveAction(req.getCorrectiveAction());
    }
}

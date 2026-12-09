package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.ProductionBatch;
import com.biofab.domain.enums.BatchStatus;
import com.biofab.dto.request.BatchRequest;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProductionBatchRepository;
import com.biofab.repository.ProductionLineRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/batches")
public class BatchController {

    private final ProductionBatchRepository repo;
    private final FermentationRunRepository runRepository;
    private final ProductionLineRepository lineRepository;
    private final AuditService auditService;

    public BatchController(ProductionBatchRepository repo, FermentationRunRepository runRepository,
                           ProductionLineRepository lineRepository, AuditService auditService) {
        this.repo = repo;
        this.runRepository = runRepository;
        this.lineRepository = lineRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(required = false) BatchStatus status,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        if (status != null) {
            return ApiResponse.ok(PageResponse.of(repo.findByStatus(status, PageRequest.of(page, size))));
        }
        return ApiResponse.ok(PageResponse.of(repo.findAll(PageRequest.of(page, size))));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductionBatch> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", id)));
    }

    @GetMapping("/{id}/traceability")
    public ApiResponse<Map<String, Object>> traceability(@PathVariable Long id) {
        ProductionBatch batch = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", id));
        return ApiResponse.ok(Map.of(
                "batch", batch,
                "fermentationRun", batch.getFermentationRun() != null ? batch.getFermentationRun() : "NONE"
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProductionBatch> create(@Valid @RequestBody BatchRequest req,
                                               @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (repo.existsByBatchCode(req.getBatchCode())) {
            throw new ApiException("Batch code already exists", HttpStatus.CONFLICT);
        }
        ProductionBatch batch = new ProductionBatch();
        apply(batch, req);
        batch.setCreatedBy(principal.getUser());
        ProductionBatch saved = repo.save(batch);
        auditService.log(principal.getUsername(), "BATCH_CREATE", "ProductionBatch", saved.getId().toString(), saved.getBatchCode());
        return ApiResponse.ok("Batch created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProductionBatch> update(@PathVariable Long id, @Valid @RequestBody BatchRequest req,
                                               @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProductionBatch batch = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", id));
        apply(batch, req);
        ProductionBatch saved = repo.save(batch);
        auditService.log(principal.getUsername(), "BATCH_UPDATE", "ProductionBatch", id.toString(), saved.getBatchCode());
        return ApiResponse.ok("Batch updated", saved);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProductionBatch> changeStatus(@PathVariable Long id, @RequestParam BatchStatus status,
                                                     @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProductionBatch batch = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", id));
        batch.setStatus(status);
        if (status == BatchStatus.IN_PROGRESS && batch.getStartedAt() == null) {
            batch.setStartedAt(Instant.now());
        }
        if ((status == BatchStatus.COMPLETED || status == BatchStatus.RELEASED || status == BatchStatus.REJECTED)
                && batch.getCompletedAt() == null) {
            batch.setCompletedAt(Instant.now());
        }
        ProductionBatch saved = repo.save(batch);
        auditService.log(principal.getUsername(), "BATCH_STATUS", "ProductionBatch", id.toString(), status.name());
        return ApiResponse.ok("Batch status updated", saved);
    }

    private void apply(ProductionBatch batch, BatchRequest req) {
        batch.setBatchCode(req.getBatchCode());
        if (req.getFermentationRunId() != null) {
            batch.setFermentationRun(runRepository.findById(req.getFermentationRunId())
                    .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId())));
        }
        if (req.getProductionLineId() != null) {
            batch.setProductionLine(lineRepository.findById(req.getProductionLineId())
                    .orElseThrow(() -> ResourceNotFoundException.of("ProductionLine", req.getProductionLineId())));
        }
        if (req.getStatus() != null) batch.setStatus(req.getStatus());
        batch.setProductName(req.getProductName());
        batch.setPlannedQuantity(req.getPlannedQuantity());
        batch.setActualQuantity(req.getActualQuantity());
        batch.setUnit(req.getUnit());
        batch.setYieldPercent(req.getYieldPercent());
        if (req.getStartedAt() != null) batch.setStartedAt(req.getStartedAt());
        if (req.getCompletedAt() != null) batch.setCompletedAt(req.getCompletedAt());
        batch.setNotes(req.getNotes());
    }
}

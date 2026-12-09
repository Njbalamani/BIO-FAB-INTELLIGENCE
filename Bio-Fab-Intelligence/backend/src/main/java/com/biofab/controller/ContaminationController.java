package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.ContaminationAlert;
import com.biofab.dto.request.ContaminationAlertRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.ContaminationAlertRepository;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/contamination")
public class ContaminationController {

    private final ContaminationAlertRepository repo;
    private final BioreactorRepository bioreactorRepository;
    private final FermentationRunRepository runRepository;
    private final AuditService auditService;

    public ContaminationController(ContaminationAlertRepository repo, BioreactorRepository bioreactorRepository,
                                   FermentationRunRepository runRepository, AuditService auditService) {
        this.repo = repo;
        this.bioreactorRepository = bioreactorRepository;
        this.runRepository = runRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<ContaminationAlert>> list(@RequestParam(required = false) Boolean unacknowledged) {
        return ApiResponse.ok(Boolean.TRUE.equals(unacknowledged) ? repo.findByAcknowledgedFalse() : repo.findAll());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR','ANALYST')")
    public ApiResponse<ContaminationAlert> create(@Valid @RequestBody ContaminationAlertRequest req,
                                                  @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ContaminationAlert a = new ContaminationAlert();
        if (req.getBioreactorId() != null) {
            a.setBioreactor(bioreactorRepository.findById(req.getBioreactorId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId())));
        }
        if (req.getFermentationRunId() != null) {
            a.setFermentationRun(runRepository.findById(req.getFermentationRunId())
                    .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId())));
        }
        a.setSeverity(req.getSeverity());
        a.setDetectionMethod(req.getDetectionMethod());
        a.setConfidenceScore(req.getConfidenceScore());
        a.setDescription(req.getDescription());
        a.setDetectedAt(Instant.now());
        ContaminationAlert saved = repo.save(a);
        auditService.log(principal.getUsername(), "CONTAMINATION_ALERT", "ContaminationAlert", saved.getId().toString(), req.getSeverity().name());
        return ApiResponse.ok("Contamination alert raised", saved);
    }

    @PatchMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ContaminationAlert> acknowledge(@PathVariable Long id,
                                                       @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ContaminationAlert a = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ContaminationAlert", id));
        a.setAcknowledged(true);
        a.setAcknowledgedBy(principal.getUsername());
        a.setAcknowledgedAt(Instant.now());
        return ApiResponse.ok("Alert acknowledged", repo.save(a));
    }
}

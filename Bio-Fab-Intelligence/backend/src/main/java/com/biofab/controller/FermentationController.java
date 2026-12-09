package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Bioreactor;
import com.biofab.domain.entity.FermentationRun;
import com.biofab.domain.enums.FermentationStatus;
import com.biofab.dto.request.FermentationRunRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProcessReadingRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/fermentation")
public class FermentationController {

    private final FermentationRunRepository repo;
    private final BioreactorRepository bioreactorRepository;
    private final ProcessReadingRepository readingRepository;
    private final AuditService auditService;

    public FermentationController(FermentationRunRepository repo, BioreactorRepository bioreactorRepository,
                                  ProcessReadingRepository readingRepository, AuditService auditService) {
        this.repo = repo;
        this.bioreactorRepository = bioreactorRepository;
        this.readingRepository = readingRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam(required = false) FermentationStatus status,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size,
                                    @RequestParam(required = false) Long bioreactorId) {
        if (bioreactorId != null) {
            return ApiResponse.ok(repo.findByBioreactorId(bioreactorId));
        }
        if (status != null) {
            return ApiResponse.ok(PageResponse.of(repo.findByStatus(status, PageRequest.of(page, size))));
        }
        return ApiResponse.ok(PageResponse.of(repo.findAll(PageRequest.of(page, size))));
    }

    @GetMapping("/{id}")
    public ApiResponse<FermentationRun> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", id)));
    }

    @GetMapping("/{id}/readings")
    public ApiResponse<List<com.biofab.domain.entity.ProcessReading>> readings(@PathVariable Long id) {
        return ApiResponse.ok(readingRepository.findByFermentationRunIdOrderByRecordedAtAsc(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<FermentationRun> create(@Valid @RequestBody FermentationRunRequest req,
                                               @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (repo.existsByRunCode(req.getRunCode())) {
            throw new ApiException("Run code already exists", HttpStatus.CONFLICT);
        }
        FermentationRun run = new FermentationRun();
        apply(run, req);
        run.setOperator(principal.getUser());
        FermentationRun saved = repo.save(run);
        auditService.log(principal.getUsername(), "FERMENTATION_CREATE", "FermentationRun", saved.getId().toString(), saved.getRunCode());
        return ApiResponse.ok("Fermentation run created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<FermentationRun> update(@PathVariable Long id, @Valid @RequestBody FermentationRunRequest req,
                                               @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        FermentationRun run = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", id));
        apply(run, req);
        FermentationRun saved = repo.save(run);
        auditService.log(principal.getUsername(), "FERMENTATION_UPDATE", "FermentationRun", id.toString(), saved.getRunCode());
        return ApiResponse.ok("Fermentation run updated", saved);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<FermentationRun> changeStatus(@PathVariable Long id, @RequestParam FermentationStatus status,
                                                     @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        FermentationRun run = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", id));
        run.setStatus(status);
        if (status == FermentationStatus.RUNNING && run.getStartTime() == null) {
            run.setStartTime(Instant.now());
        }
        if (status == FermentationStatus.HARVESTED || status == FermentationStatus.COMPLETED) {
            run.setEndTime(Instant.now());
        }
        FermentationRun saved = repo.save(run);
        auditService.log(principal.getUsername(), "FERMENTATION_STATUS", "FermentationRun", id.toString(), status.name());
        return ApiResponse.ok("Status updated", saved);
    }

    private void apply(FermentationRun run, FermentationRunRequest req) {
        Bioreactor b = bioreactorRepository.findById(req.getBioreactorId())
                .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId()));
        run.setRunCode(req.getRunCode());
        run.setBioreactor(b);
        if (req.getStatus() != null) run.setStatus(req.getStatus());
        run.setOrganism(req.getOrganism());
        run.setMedium(req.getMedium());
        run.setTargetProduct(req.getTargetProduct());
        run.setPlannedDurationHours(req.getPlannedDurationHours());
        run.setStartTime(req.getStartTime());
        run.setInitialVolumeLiters(req.getInitialVolumeLiters());
        run.setNotes(req.getNotes());
    }
}

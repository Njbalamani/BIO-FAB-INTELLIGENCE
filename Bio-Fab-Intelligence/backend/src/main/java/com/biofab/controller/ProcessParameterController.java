package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.FermentationRun;
import com.biofab.domain.entity.ProcessParameter;
import com.biofab.dto.request.ProcessParameterRequest;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProcessParameterRepository;
import com.biofab.repository.ProcessReadingRepository;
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
@RequestMapping("/api/v1/process-parameters")
public class ProcessParameterController {

    private final ProcessParameterRepository repo;
    private final FermentationRunRepository runRepository;
    private final ProcessReadingRepository readingRepository;
    private final AuditService auditService;

    public ProcessParameterController(ProcessParameterRepository repo, FermentationRunRepository runRepository,
                                      ProcessReadingRepository readingRepository, AuditService auditService) {
        this.repo = repo;
        this.runRepository = runRepository;
        this.readingRepository = readingRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<ProcessParameter>> list(@RequestParam(required = false) Long fermentationRunId) {
        if (fermentationRunId == null) {
            return ApiResponse.ok(repo.findAll());
        }
        return ApiResponse.ok(repo.findByFermentationRunId(fermentationRunId));
    }

    @GetMapping("/analytics/{bioreactorId}")
    public ApiResponse<Map<String, Object>> analytics(@PathVariable Long bioreactorId,
                                                      @RequestParam(defaultValue = "24") int hours) {
        Instant after = Instant.now().minus(hours, ChronoUnit.HOURS);
        Map<String, Object> result = new LinkedHashMap<>();
        for (var type : readingRepository.findDistinctParameterTypes(bioreactorId)) {
            var readings = readingRepository
                    .findByBioreactorIdAndParameterTypeAndRecordedAtAfterOrderByRecordedAtAsc(bioreactorId, type, after);
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("count", readings.size());
            if (!readings.isEmpty()) {
                double min = readings.stream().mapToDouble(r -> r.getValue()).min().orElse(0);
                double max = readings.stream().mapToDouble(r -> r.getValue()).max().orElse(0);
                double avg = readings.stream().mapToDouble(r -> r.getValue()).average().orElse(0);
                stats.put("min", round(min));
                stats.put("max", round(max));
                stats.put("avg", round(avg));
                stats.put("unit", readings.get(0).getUnit());
            }
            result.put(type.name(), stats);
        }
        return ApiResponse.ok(result);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProcessParameter> create(@Valid @RequestBody ProcessParameterRequest req,
                                                @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        FermentationRun run = runRepository.findById(req.getFermentationRunId())
                .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId()));
        ProcessParameter p = new ProcessParameter();
        p.setFermentationRun(run);
        apply(p, req);
        ProcessParameter saved = repo.save(p);
        auditService.log(principal.getUsername(), "PROCESS_PARAMETER_CREATE", "ProcessParameter", saved.getId().toString(), req.getParameterType().name());
        return ApiResponse.ok("Parameter configured", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProcessParameter> update(@PathVariable Long id, @Valid @RequestBody ProcessParameterRequest req,
                                                @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessParameter p = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessParameter", id));
        apply(p, req);
        ProcessParameter saved = repo.save(p);
        auditService.log(principal.getUsername(), "PROCESS_PARAMETER_UPDATE", "ProcessParameter", id.toString(), req.getParameterType().name());
        return ApiResponse.ok("Parameter updated", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessParameter p = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessParameter", id));
        repo.delete(p);
        auditService.log(principal.getUsername(), "PROCESS_PARAMETER_DELETE", "ProcessParameter", id.toString(), p.getParameterType().name());
        return ApiResponse.ok("Parameter deleted", null);
    }

    private void apply(ProcessParameter p, ProcessParameterRequest req) {
        p.setParameterType(req.getParameterType());
        p.setLabel(req.getLabel());
        p.setTargetValue(req.getTargetValue());
        p.setMinValue(req.getMinValue());
        p.setMaxValue(req.getMaxValue());
        p.setUnit(req.getUnit());
        if (req.getControlMode() != null) p.setControlMode(req.getControlMode());
    }

    private double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}

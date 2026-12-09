package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Bioreactor;
import com.biofab.domain.entity.FermentationRun;
import com.biofab.domain.entity.ProcessReading;
import com.biofab.dto.request.ProcessReadingRequest;
import com.biofab.dto.request.TelemetryBatchRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProcessReadingRepository;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/process-parameters/readings")
public class TelemetryController {

    private final ProcessReadingRepository readingRepository;
    private final BioreactorRepository bioreactorRepository;
    private final FermentationRunRepository runRepository;

    public TelemetryController(ProcessReadingRepository readingRepository,
                               BioreactorRepository bioreactorRepository,
                               FermentationRunRepository runRepository) {
        this.readingRepository = readingRepository;
        this.bioreactorRepository = bioreactorRepository;
        this.runRepository = runRepository;
    }

    @GetMapping("/{bioreactorId}")
    public ApiResponse<List<ProcessReading>> list(@PathVariable Long bioreactorId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "100") int size) {
        return ApiResponse.ok(readingRepository
                .findByBioreactorIdOrderByRecordedAtDesc(bioreactorId,
                        org.springframework.data.domain.PageRequest.of(page, size))
                .getContent());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<ProcessReading> ingest(@Valid @RequestBody ProcessReadingRequest req) {
        Bioreactor b = bioreactorRepository.findById(req.getBioreactorId())
                .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId()));
        ProcessReading r = new ProcessReading();
        r.setBioreactor(b);
        if (req.getFermentationRunId() != null) {
            FermentationRun run = runRepository.findById(req.getFermentationRunId())
                    .orElseThrow(() -> ResourceNotFoundException.of("FermentationRun", req.getFermentationRunId()));
            r.setFermentationRun(run);
        }
        r.setParameterType(req.getParameterType());
        r.setValue(req.getValue());
        r.setUnit(req.getUnit());
        r.setSensorTag(req.getSensorTag());
        r.setRecordedAt(Instant.now());
        return ApiResponse.ok("Reading ingested", readingRepository.save(r));
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<Map<String, Object>> ingestBatch(@Valid @RequestBody TelemetryBatchRequest req) {
        Bioreactor b = bioreactorRepository.findById(req.getBioreactorId())
                .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId()));
        FermentationRun run = null;
        if (req.getFermentationRunId() != null) {
            run = runRepository.findById(req.getFermentationRunId()).orElse(null);
        }
        List<ProcessReading> saved = new ArrayList<>();
        for (var p : req.getPoints()) {
            ProcessReading r = new ProcessReading();
            r.setBioreactor(b);
            r.setFermentationRun(run);
            r.setParameterType(p.getParameterType());
            r.setValue(p.getValue());
            r.setUnit(p.getUnit());
            r.setSensorTag(p.getSensorTag());
            r.setRecordedAt(p.getRecordedAt() != null ? p.getRecordedAt() : Instant.now());
            saved.add(r);
        }
        readingRepository.saveAll(saved);
        return ApiResponse.ok(Map.of("ingested", saved.size(), "bioreactorId", b.getId()));
    }
}

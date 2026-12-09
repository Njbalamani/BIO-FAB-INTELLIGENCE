package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Bioreactor;
import com.biofab.domain.entity.ProcessSensor;
import com.biofab.dto.request.SensorRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.ProcessSensorRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sensors")
public class SensorController {

    private final ProcessSensorRepository repo;
    private final BioreactorRepository bioreactorRepository;
    private final AuditService auditService;

    public SensorController(ProcessSensorRepository repo, BioreactorRepository bioreactorRepository,
                            AuditService auditService) {
        this.repo = repo;
        this.bioreactorRepository = bioreactorRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<ProcessSensor>> list(@RequestParam(required = false) Long bioreactorId) {
        return ApiResponse.ok(bioreactorId != null ? repo.findByBioreactorId(bioreactorId) : repo.findAll());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<ProcessSensor> create(@Valid @RequestBody SensorRequest req,
                                             @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Bioreactor b = bioreactorRepository.findById(req.getBioreactorId())
                .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId()));
        ProcessSensor s = new ProcessSensor();
        s.setSensorTag(req.getSensorTag() != null ? req.getSensorTag() : "SENSOR-" + System.nanoTime());
        s.setName(req.getName() != null ? req.getName() : req.getParameterType().name());
        s.setBioreactor(b);
        s.setParameterType(req.getParameterType());
        s.setUnit(req.getUnit());
        s.setMinValue(req.getMinValue());
        s.setMaxValue(req.getMaxValue());
        if (req.getStatus() != null) s.setStatus(req.getStatus());
        s.setMqttTopic(req.getMqttTopic() != null ? req.getMqttTopic()
                : "biofab/bioreactor/" + b.getId() + "/" + req.getParameterType().name().toLowerCase());
        ProcessSensor saved = repo.save(s);
        auditService.log(principal.getUsername(), "SENSOR_CREATE", "ProcessSensor", saved.getId().toString(), saved.getSensorTag());
        return ApiResponse.ok("Sensor registered", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProcessSensor s = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProcessSensor", id));
        repo.delete(s);
        auditService.log(principal.getUsername(), "SENSOR_DELETE", "ProcessSensor", id.toString(), s.getSensorTag());
        return ApiResponse.ok("Sensor deleted", null);
    }
}

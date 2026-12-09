package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Equipment;
import com.biofab.domain.entity.EquipmentMaintenance;
import com.biofab.domain.enums.EquipmentStatus;
import com.biofab.domain.enums.MaintenanceStatus;
import com.biofab.dto.request.MaintenanceRequest;
import com.biofab.repository.EquipmentMaintenanceRepository;
import com.biofab.repository.EquipmentRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/maintenance")
public class MaintenanceController {

    private final EquipmentMaintenanceRepository repo;
    private final EquipmentRepository equipmentRepository;
    private final AuditService auditService;

    public MaintenanceController(EquipmentMaintenanceRepository repo, EquipmentRepository equipmentRepository,
                                 AuditService auditService) {
        this.repo = repo;
        this.equipmentRepository = equipmentRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<EquipmentMaintenance>> list(@RequestParam(required = false) MaintenanceStatus status,
                                                        @RequestParam(required = false) Long equipmentId) {
        if (equipmentId != null) return ApiResponse.ok(repo.findByEquipmentIdOrderByScheduledDateDesc(equipmentId));
        if (status != null) return ApiResponse.ok(repo.findByStatus(status));
        return ApiResponse.ok(repo.findAll());
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String, Object>> summary() {
        return ApiResponse.ok(Map.of(
                "scheduled", repo.findByStatus(MaintenanceStatus.SCHEDULED).size(),
                "inProgress", repo.findByStatus(MaintenanceStatus.IN_PROGRESS).size(),
                "completed", repo.findByStatus(MaintenanceStatus.COMPLETED).size(),
                "overdue", repo.findByStatus(MaintenanceStatus.OVERDUE).size(),
                "total", repo.count()
        ));
    }

    @GetMapping("/{id}")
    public ApiResponse<EquipmentMaintenance> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("EquipmentMaintenance", id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<EquipmentMaintenance> create(@Valid @RequestBody MaintenanceRequest req,
                                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Equipment eq = equipmentRepository.findById(req.getEquipmentId())
                .orElseThrow(() -> ResourceNotFoundException.of("Equipment", req.getEquipmentId()));
        EquipmentMaintenance m = new EquipmentMaintenance();
        m.setEquipment(eq);
        apply(m, req);
        EquipmentMaintenance saved = repo.save(m);
        auditService.log(principal.getUsername(), "MAINTENANCE_CREATE", "EquipmentMaintenance", saved.getId().toString(), saved.getTitle());
        return ApiResponse.ok("Maintenance scheduled", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<EquipmentMaintenance> update(@PathVariable Long id, @Valid @RequestBody MaintenanceRequest req,
                                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        EquipmentMaintenance m = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("EquipmentMaintenance", id));
        apply(m, req);
        EquipmentMaintenance saved = repo.save(m);
        auditService.log(principal.getUsername(), "MAINTENANCE_UPDATE", "EquipmentMaintenance", id.toString(), saved.getTitle());
        return ApiResponse.ok("Maintenance updated", saved);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<EquipmentMaintenance> complete(@PathVariable Long id,
                                                      @RequestParam(required = false) String performedBy,
                                                      @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        EquipmentMaintenance m = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("EquipmentMaintenance", id));
        m.setStatus(MaintenanceStatus.COMPLETED);
        m.setCompletedDate(Instant.now());
        m.setPerformedBy(performedBy != null ? performedBy : principal.getUsername());
        Equipment eq = m.getEquipment();
        eq.setLastMaintenanceDate(Instant.now());
        eq.setStatus(EquipmentStatus.OPERATIONAL);
        eq.setHealthScore(100.0);
        equipmentRepository.save(eq);
        EquipmentMaintenance saved = repo.save(m);
        auditService.log(principal.getUsername(), "MAINTENANCE_COMPLETE", "EquipmentMaintenance", id.toString(), saved.getTitle());
        return ApiResponse.ok("Maintenance completed", saved);
    }

    private void apply(EquipmentMaintenance m, MaintenanceRequest req) {
        if (req.getType() != null) m.setType(req.getType());
        if (req.getStatus() != null) m.setStatus(req.getStatus());
        m.setTitle(req.getTitle());
        m.setDescription(req.getDescription());
        m.setScheduledDate(req.getScheduledDate());
        if (req.getCompletedDate() != null) m.setCompletedDate(req.getCompletedDate());
        m.setPerformedBy(req.getPerformedBy());
        m.setCost(req.getCost());
        m.setIncidentReport(req.getIncidentReport());
        m.setDowntimeHours(req.getDowntimeHours());
    }
}

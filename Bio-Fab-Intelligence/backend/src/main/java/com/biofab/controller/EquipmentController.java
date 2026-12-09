package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Equipment;
import com.biofab.dto.request.EquipmentRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.EquipmentMaintenanceRepository;
import com.biofab.repository.EquipmentRepository;
import com.biofab.repository.FacilityRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentController {

    private final EquipmentRepository repo;
    private final FacilityRepository facilityRepository;
    private final BioreactorRepository bioreactorRepository;
    private final EquipmentMaintenanceRepository maintenanceRepository;
    private final AuditService auditService;

    public EquipmentController(EquipmentRepository repo, FacilityRepository facilityRepository,
                               BioreactorRepository bioreactorRepository,
                               EquipmentMaintenanceRepository maintenanceRepository, AuditService auditService) {
        this.repo = repo;
        this.facilityRepository = facilityRepository;
        this.bioreactorRepository = bioreactorRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<Equipment>> list(@RequestParam(required = false) Long facilityId) {
        return ApiResponse.ok(facilityId != null ? repo.findByFacilityId(facilityId) : repo.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Equipment> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Equipment", id)));
    }

    @GetMapping("/{id}/health")
    public ApiResponse<Object> health(@PathVariable Long id) {
        Equipment e = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Equipment", id));
        return ApiResponse.ok(java.util.Map.of(
                "equipmentId", id,
                "assetTag", e.getAssetTag(),
                "healthScore", e.getHealthScore(),
                "status", e.getStatus(),
                "maintenanceCount", maintenanceRepository.findByEquipmentId(id).size()
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<Equipment> create(@Valid @RequestBody EquipmentRequest req,
                                         @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (repo.existsByAssetTag(req.getAssetTag())) {
            throw new ApiException("Asset tag already exists", HttpStatus.CONFLICT);
        }
        Equipment e = new Equipment();
        apply(e, req);
        Equipment saved = repo.save(e);
        auditService.log(principal.getUsername(), "EQUIPMENT_CREATE", "Equipment", saved.getId().toString(), saved.getName());
        return ApiResponse.ok("Equipment created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<Equipment> update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest req,
                                         @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Equipment e = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Equipment", id));
        apply(e, req);
        Equipment saved = repo.save(e);
        auditService.log(principal.getUsername(), "EQUIPMENT_UPDATE", "Equipment", id.toString(), saved.getName());
        return ApiResponse.ok("Equipment updated", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Equipment e = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Equipment", id));
        repo.delete(e);
        auditService.log(principal.getUsername(), "EQUIPMENT_DELETE", "Equipment", id.toString(), e.getName());
        return ApiResponse.ok("Equipment deleted", null);
    }

    private void apply(Equipment e, EquipmentRequest req) {
        e.setAssetTag(req.getAssetTag());
        e.setName(req.getName());
        e.setCategory(req.getCategory());
        if (req.getFacilityId() != null) {
            e.setFacility(facilityRepository.findById(req.getFacilityId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Facility", req.getFacilityId())));
        }
        if (req.getBioreactorId() != null) {
            e.setBioreactor(bioreactorRepository.findById(req.getBioreactorId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", req.getBioreactorId())));
        }
        if (req.getStatus() != null) e.setStatus(req.getStatus());
        e.setManufacturer(req.getManufacturer());
        e.setModel(req.getModel());
        e.setSerialNumber(req.getSerialNumber());
        if (req.getInstallDate() != null) e.setInstallDate(req.getInstallDate());
        if (req.getHealthScore() != null) e.setHealthScore(req.getHealthScore());
        if (req.getNextMaintenanceDate() != null) e.setNextMaintenanceDate(req.getNextMaintenanceDate());
        if (req.getOperatingHours() != null) e.setOperatingHours(req.getOperatingHours());
    }
}

package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.MaterialUsage;
import com.biofab.domain.entity.ProductionBatch;
import com.biofab.domain.entity.RawMaterial;
import com.biofab.dto.request.MaterialRequest;
import com.biofab.dto.request.MaterialUsageRequest;
import com.biofab.repository.MaterialUsageRepository;
import com.biofab.repository.ProductionBatchRepository;
import com.biofab.repository.RawMaterialRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/materials")
public class MaterialController {

    private final RawMaterialRepository materialRepository;
    private final MaterialUsageRepository usageRepository;
    private final ProductionBatchRepository batchRepository;
    private final AuditService auditService;

    public MaterialController(RawMaterialRepository materialRepository, MaterialUsageRepository usageRepository,
                              ProductionBatchRepository batchRepository, AuditService auditService) {
        this.materialRepository = materialRepository;
        this.usageRepository = usageRepository;
        this.batchRepository = batchRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<RawMaterial>> list() {
        return ApiResponse.ok(materialRepository.findAll());
    }

    @GetMapping("/low-stock")
    public ApiResponse<List<RawMaterial>> lowStock() {
        return ApiResponse.ok(materialRepository.findLowStock());
    }

    @GetMapping("/{id}")
    public ApiResponse<RawMaterial> get(@PathVariable Long id) {
        return ApiResponse.ok(materialRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("RawMaterial", id)));
    }

    @GetMapping("/{id}/usage")
    public ApiResponse<List<MaterialUsage>> usage(@PathVariable Long id) {
        return ApiResponse.ok(usageRepository.findByRawMaterialId(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<RawMaterial> create(@Valid @RequestBody MaterialRequest req,
                                           @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (materialRepository.existsByMaterialCode(req.getMaterialCode())) {
            throw new ApiException("Material code already exists", HttpStatus.CONFLICT);
        }
        RawMaterial m = new RawMaterial();
        apply(m, req);
        RawMaterial saved = materialRepository.save(m);
        auditService.log(principal.getUsername(), "MATERIAL_CREATE", "RawMaterial", saved.getId().toString(), saved.getName());
        return ApiResponse.ok("Material created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<RawMaterial> update(@PathVariable Long id, @Valid @RequestBody MaterialRequest req,
                                           @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        RawMaterial m = materialRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("RawMaterial", id));
        apply(m, req);
        RawMaterial saved = materialRepository.save(m);
        auditService.log(principal.getUsername(), "MATERIAL_UPDATE", "RawMaterial", id.toString(), saved.getName());
        return ApiResponse.ok("Material updated", saved);
    }

    @PostMapping("/usage")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<MaterialUsage> recordUsage(@Valid @RequestBody MaterialUsageRequest req,
                                                  @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        RawMaterial material = materialRepository.findById(req.getRawMaterialId())
                .orElseThrow(() -> ResourceNotFoundException.of("RawMaterial", req.getRawMaterialId()));
        if (material.getQuantityOnHand() < req.getQuantity()) {
            throw new ApiException("Insufficient material on hand", HttpStatus.CONFLICT);
        }
        MaterialUsage usage = new MaterialUsage();
        usage.setRawMaterial(material);
        usage.setQuantity(req.getQuantity());
        usage.setUnit(req.getUnit() != null ? req.getUnit() : material.getUnit());
        usage.setNotes(req.getNotes());
        usage.setUsedAt(Instant.now());
        usage.setUsedBy(principal.getUser());
        if (req.getProductionBatchId() != null) {
            ProductionBatch batch = batchRepository.findById(req.getProductionBatchId())
                    .orElseThrow(() -> ResourceNotFoundException.of("ProductionBatch", req.getProductionBatchId()));
            usage.setProductionBatch(batch);
        }
        material.setQuantityOnHand(material.getQuantityOnHand() - req.getQuantity());
        materialRepository.save(material);
        MaterialUsage saved = usageRepository.save(usage);
        auditService.log(principal.getUsername(), "MATERIAL_USAGE", "RawMaterial", material.getId().toString(),
                "Used " + req.getQuantity() + " " + usage.getUnit());
        return ApiResponse.ok("Material usage recorded", saved);
    }

    private void apply(RawMaterial m, MaterialRequest req) {
        m.setMaterialCode(req.getMaterialCode());
        m.setName(req.getName());
        m.setCategory(req.getCategory());
        m.setUnit(req.getUnit());
        if (req.getQuantityOnHand() != null) m.setQuantityOnHand(req.getQuantityOnHand());
        m.setReorderLevel(req.getReorderLevel());
        m.setLotNumber(req.getLotNumber());
        m.setSupplier(req.getSupplier());
        m.setExpiryDate(req.getExpiryDate());
        m.setStorageConditions(req.getStorageConditions());
        m.setUnitCost(req.getUnitCost());
    }
}

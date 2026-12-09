package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Facility;
import com.biofab.domain.entity.ProductionLine;
import com.biofab.dto.request.ProductionLineRequest;
import com.biofab.repository.FacilityRepository;
import com.biofab.repository.ProductionLineRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/production-lines")
public class ProductionLineController {

    private final ProductionLineRepository repo;
    private final FacilityRepository facilityRepository;
    private final AuditService auditService;

    public ProductionLineController(ProductionLineRepository repo, FacilityRepository facilityRepository,
                                    AuditService auditService) {
        this.repo = repo;
        this.facilityRepository = facilityRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<ProductionLine>> list(@RequestParam(required = false) Long facilityId) {
        return ApiResponse.ok(facilityId != null ? repo.findByFacilityId(facilityId) : repo.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductionLine> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionLine", id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<ProductionLine> create(@Valid @RequestBody ProductionLineRequest req,
                                              @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (repo.existsByCode(req.getCode())) {
            throw new ApiException("Production line code already exists", HttpStatus.CONFLICT);
        }
        ProductionLine pl = new ProductionLine();
        apply(pl, req);
        ProductionLine saved = repo.save(pl);
        auditService.log(principal.getUsername(), "PRODUCTION_LINE_CREATE", "ProductionLine", saved.getId().toString(), saved.getName());
        return ApiResponse.ok("Production line created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<ProductionLine> update(@PathVariable Long id, @Valid @RequestBody ProductionLineRequest req,
                                              @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProductionLine pl = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionLine", id));
        apply(pl, req);
        ProductionLine saved = repo.save(pl);
        auditService.log(principal.getUsername(), "PRODUCTION_LINE_UPDATE", "ProductionLine", id.toString(), saved.getName());
        return ApiResponse.ok("Production line updated", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        ProductionLine pl = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("ProductionLine", id));
        repo.delete(pl);
        auditService.log(principal.getUsername(), "PRODUCTION_LINE_DELETE", "ProductionLine", id.toString(), pl.getName());
        return ApiResponse.ok("Production line deleted", null);
    }

    private void apply(ProductionLine pl, ProductionLineRequest req) {
        Facility facility = facilityRepository.findById(req.getFacilityId())
                .orElseThrow(() -> ResourceNotFoundException.of("Facility", req.getFacilityId()));
        pl.setCode(req.getCode());
        pl.setName(req.getName());
        pl.setFacility(facility);
        if (req.getStatus() != null) pl.setStatus(req.getStatus());
        pl.setCapacityUnitsPerDay(req.getCapacityUnitsPerDay());
        pl.setDescription(req.getDescription());
        pl.setScheduleNotes(req.getScheduleNotes());
    }
}

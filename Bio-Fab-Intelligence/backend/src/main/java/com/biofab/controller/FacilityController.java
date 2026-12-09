package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.domain.entity.Facility;
import com.biofab.dto.request.FacilityRequest;
import com.biofab.repository.FacilityRepository;
import com.biofab.service.AuditService;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/facilities")
public class FacilityController {

    private final FacilityRepository facilityRepository;
    private final AuditService auditService;

    public FacilityController(FacilityRepository facilityRepository, AuditService auditService) {
        this.facilityRepository = facilityRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<Facility>> list() {
        return ApiResponse.ok(facilityRepository.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Facility> get(@PathVariable Long id) {
        return ApiResponse.ok(facilityRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Facility", id)));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<Facility> create(@Valid @RequestBody FacilityRequest req,
                                        @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (facilityRepository.existsByCode(req.getCode())) {
            throw new ApiException("Facility code already exists", HttpStatus.CONFLICT);
        }
        Facility f = new Facility();
        apply(f, req);
        Facility saved = facilityRepository.save(f);
        auditService.log(principal.getUsername(), "FACILITY_CREATE", "Facility", saved.getId().toString(), saved.getName());
        return ApiResponse.ok("Facility created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<Facility> update(@PathVariable Long id, @Valid @RequestBody FacilityRequest req,
                                        @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Facility f = facilityRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Facility", id));
        apply(f, req);
        Facility saved = facilityRepository.save(f);
        auditService.log(principal.getUsername(), "FACILITY_UPDATE", "Facility", id.toString(), saved.getName());
        return ApiResponse.ok("Facility updated", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Facility f = facilityRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Facility", id));
        facilityRepository.delete(f);
        auditService.log(principal.getUsername(), "FACILITY_DELETE", "Facility", id.toString(), f.getName());
        return ApiResponse.ok("Facility deleted", null);
    }

    private void apply(Facility f, FacilityRequest req) {
        f.setCode(req.getCode());
        f.setName(req.getName());
        f.setLocation(req.getLocation());
        f.setCountry(req.getCountry());
        if (req.getStatus() != null) f.setStatus(req.getStatus());
        f.setProductionCapacityLiters(req.getProductionCapacityLiters());
        f.setContactEmail(req.getContactEmail());
        f.setDescription(req.getDescription());
    }
}

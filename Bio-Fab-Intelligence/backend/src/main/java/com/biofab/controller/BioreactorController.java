package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Bioreactor;
import com.biofab.domain.entity.ProductionLine;
import com.biofab.dto.request.BioreactorRequest;
import com.biofab.repository.BioreactorRepository;
import com.biofab.repository.ProductionLineRepository;
import com.biofab.repository.ProcessReadingRepository;
import com.biofab.service.AuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/bioreactors")
public class BioreactorController {

    private final BioreactorRepository repo;
    private final ProductionLineRepository productionLineRepository;
    private final ProcessReadingRepository readingRepository;
    private final AuditService auditService;

    public BioreactorController(BioreactorRepository repo, ProductionLineRepository productionLineRepository,
                                ProcessReadingRepository readingRepository, AuditService auditService) {
        this.repo = repo;
        this.productionLineRepository = productionLineRepository;
        this.readingRepository = readingRepository;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<Bioreactor>> list(@RequestParam(required = false) Long productionLineId) {
        return ApiResponse.ok(productionLineId != null ? repo.findByProductionLineId(productionLineId) : repo.findAll());
    }

    @GetMapping("/{id}")
    public ApiResponse<Bioreactor> get(@PathVariable Long id) {
        return ApiResponse.ok(repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", id)));
    }

    @GetMapping("/{id}/performance")
    public ApiResponse<Map<String, Object>> performance(@PathVariable Long id) {
        Bioreactor b = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", id));
        long readingCount = readingRepository
                .findByBioreactorIdOrderByRecordedAtDesc(id, org.springframework.data.domain.PageRequest.of(0, 1))
                .getTotalElements();
        return ApiResponse.ok(Map.of(
                "bioreactorId", id,
                "code", b.getCode(),
                "status", b.getStatus(),
                "totalRunHours", b.getTotalRunHours(),
                "readingCount", readingCount
        ));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<Bioreactor> create(@Valid @RequestBody BioreactorRequest req,
                                          @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        if (repo.existsByCode(req.getCode())) {
            throw new ApiException("Bioreactor code already exists", HttpStatus.CONFLICT);
        }
        Bioreactor b = new Bioreactor();
        apply(b, req);
        Bioreactor saved = repo.save(b);
        auditService.log(principal.getUsername(), "BIOREACTOR_CREATE", "Bioreactor", saved.getId().toString(), saved.getName());
        return ApiResponse.ok("Bioreactor created", saved);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','OPERATOR')")
    public ApiResponse<Bioreactor> update(@PathVariable Long id, @Valid @RequestBody BioreactorRequest req,
                                          @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Bioreactor b = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", id));
        apply(b, req);
        Bioreactor saved = repo.save(b);
        auditService.log(principal.getUsername(), "BIOREACTOR_UPDATE", "Bioreactor", id.toString(), saved.getName());
        return ApiResponse.ok("Bioreactor updated", saved);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        Bioreactor b = repo.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Bioreactor", id));
        repo.delete(b);
        auditService.log(principal.getUsername(), "BIOREACTOR_DELETE", "Bioreactor", id.toString(), b.getName());
        return ApiResponse.ok("Bioreactor deleted", null);
    }

    private void apply(Bioreactor b, BioreactorRequest req) {
        ProductionLine pl = productionLineRepository.findById(req.getProductionLineId())
                .orElseThrow(() -> ResourceNotFoundException.of("ProductionLine", req.getProductionLineId()));
        b.setCode(req.getCode());
        b.setName(req.getName());
        b.setProductionLine(pl);
        if (req.getStatus() != null) b.setStatus(req.getStatus());
        b.setCapacityLiters(req.getCapacityLiters());
        b.setModel(req.getModel());
        b.setManufacturer(req.getManufacturer());
        b.setInstallDate(req.getInstallDate());
        b.setSerialNumber(req.getSerialNumber());
    }
}

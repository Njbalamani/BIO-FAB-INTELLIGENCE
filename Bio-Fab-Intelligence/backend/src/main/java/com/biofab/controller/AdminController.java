package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.Role;
import com.biofab.domain.entity.User;
import com.biofab.domain.enums.RoleName;
import com.biofab.dto.auth.UserDto;
import com.biofab.repository.AuditLogRepository;
import com.biofab.repository.RoleRepository;
import com.biofab.repository.UserRepository;
import com.biofab.service.AuditService;
import com.biofab.service.AuthService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthService authService;
    private final AuditService auditService;

    public AdminController(UserRepository userRepository, RoleRepository roleRepository,
                           AuditLogRepository auditLogRepository, AuthService authService,
                           AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.authService = authService;
        this.auditService = auditService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResponse<UserDto>> users(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.of(userRepository.findAll(PageRequest.of(page, size)).map(authService::toDto)));
    }

    @PatchMapping("/users/{id}/roles")
    public ApiResponse<UserDto> updateRoles(@PathVariable Long id, @RequestBody Map<String, List<String>> body,
                                            @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        User user = userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
        List<String> roleNames = body.get("roles");
        if (roleNames == null || roleNames.isEmpty()) {
            throw new ApiException("roles is required");
        }
        user.getRoles().clear();
        for (String rn : roleNames) {
            RoleName name;
            try {
                name = RoleName.valueOf(rn.toUpperCase().startsWith("ROLE_") ? rn.toUpperCase() : "ROLE_" + rn.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ApiException("Invalid role: " + rn);
            }
            Role role = roleRepository.findByName(name).orElseGet(() -> roleRepository.save(new Role(name)));
            user.addRole(role);
        }
        User saved = userRepository.save(user);
        auditService.log(principal.getUsername(), "ADMIN_ROLE_UPDATE", "User", id.toString(), roleNames.toString());
        return ApiResponse.ok("Roles updated", authService.toDto(saved));
    }

    @PatchMapping("/users/{id}/enabled")
    public ApiResponse<UserDto> setEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                                           @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        User user = userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
        if (user.getId().equals(principal.getId()) && !enabled) {
            throw new ApiException("Cannot disable your own account", HttpStatus.CONFLICT);
        }
        user.setEnabled(enabled);
        User saved = userRepository.save(user);
        auditService.log(principal.getUsername(), "ADMIN_USER_ENABLED", "User", id.toString(), String.valueOf(enabled));
        return ApiResponse.ok("User status updated", authService.toDto(saved));
    }

    @GetMapping("/roles")
    public ApiResponse<List<Role>> roles() {
        return ApiResponse.ok(roleRepository.findAll());
    }

    @PostMapping("/roles")
    public ApiResponse<Role> createRole(@RequestBody Map<String, String> body,
                                        @AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        String name = body.get("name");
        if (name == null) throw new ApiException("name is required");
        RoleName rn = RoleName.valueOf(name.toUpperCase().startsWith("ROLE_") ? name.toUpperCase() : "ROLE_" + name.toUpperCase());
        Role role = roleRepository.findByName(rn).orElseGet(() -> roleRepository.save(new Role(rn)));
        auditService.log(principal.getUsername(), "ADMIN_ROLE_CREATE", "Role", role.getId().toString(), rn.name());
        return ApiResponse.ok("Role ensured", role);
    }

    @GetMapping("/audit-logs")
    public ApiResponse<PageResponse<com.biofab.domain.entity.AuditLog>> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action) {
        var pageable = PageRequest.of(page, size);
        if (actor != null && !actor.isBlank()) {
            return ApiResponse.ok(PageResponse.of(auditLogRepository.findByActorContainingIgnoreCaseOrderByTimestampDesc(actor, pageable)));
        }
        if (action != null && !action.isBlank()) {
            return ApiResponse.ok(PageResponse.of(auditLogRepository.findByActionContainingIgnoreCaseOrderByTimestampDesc(action, pageable)));
        }
        return ApiResponse.ok(PageResponse.of(auditLogRepository.findAllByOrderByTimestampDesc(pageable)));
    }

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> stats() {
        return ApiResponse.ok(Map.of(
                "users", userRepository.count(),
                "roles", roleRepository.count(),
                "auditLogs", auditLogRepository.count()
        ));
    }
}

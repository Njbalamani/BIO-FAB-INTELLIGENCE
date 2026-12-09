package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.common.PageResponse;
import com.biofab.common.exception.ApiException;
import com.biofab.common.exception.ResourceNotFoundException;
import com.biofab.domain.entity.User;
import com.biofab.dto.auth.UserDto;
import com.biofab.dto.request.ProfileUpdateRequest;
import com.biofab.repository.UserRepository;
import com.biofab.service.AuditService;
import com.biofab.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final AuditService auditService;

    public UserController(UserRepository userRepository, AuthService authService, AuditService auditService) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.auditService = auditService;
    }

    @GetMapping("/me")
    public ApiResponse<UserDto> me(@AuthenticationPrincipal com.biofab.security.UserPrincipal principal) {
        return ApiResponse.ok(authService.toDto(principal.getUser()));
    }

    @PutMapping("/me")
    public ApiResponse<UserDto> updateMe(@AuthenticationPrincipal com.biofab.security.UserPrincipal principal,
                                         @Valid @RequestBody ProfileUpdateRequest req) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> ResourceNotFoundException.of("User", principal.getId()));
        if (req.getEmail() != null && !req.getEmail().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmail(req.getEmail())) {
                throw new ApiException("Email already in use", HttpStatus.CONFLICT);
            }
            user.setEmail(req.getEmail());
        }
        if (req.getFullName() != null) user.setFullName(req.getFullName());
        if (req.getDepartment() != null) user.setDepartment(req.getDepartment());
        if (req.getPhone() != null) user.setPhone(req.getPhone());
        User saved = userRepository.save(user);
        auditService.log(principal.getUsername(), "PROFILE_UPDATE", "User", saved.getId().toString(), "Profile updated");
        return ApiResponse.ok("Profile updated", authService.toDto(saved));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public ApiResponse<PageResponse<UserDto>> list(@RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false) String q) {
        var pageable = PageRequest.of(page, size);
        var users = (q == null || q.isBlank())
                ? userRepository.findAll(pageable)
                : userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(q, q, pageable);
        return ApiResponse.ok(PageResponse.of(users.map(authService::toDto)));
    }
}

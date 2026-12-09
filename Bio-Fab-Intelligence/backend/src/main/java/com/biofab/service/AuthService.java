package com.biofab.service;

import com.biofab.common.exception.ApiException;
import com.biofab.domain.entity.Role;
import com.biofab.domain.entity.User;
import com.biofab.domain.enums.RoleName;
import com.biofab.dto.auth.AuthResponse;
import com.biofab.dto.auth.LoginRequest;
import com.biofab.dto.auth.RegisterRequest;
import com.biofab.dto.auth.UserDto;
import com.biofab.repository.RoleRepository;
import com.biofab.repository.UserRepository;
import com.biofab.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuthenticationManager authenticationManager, AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.auditService = auditService;
    }

    @Transactional
    public UserDto register(RegisterRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new ApiException("Username already taken", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new ApiException("Email already registered", HttpStatus.CONFLICT);
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setEmail(req.getEmail());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setFullName(req.getFullName());
        user.setDepartment(req.getDepartment());

        RoleName roleName = RoleName.ROLE_VIEWER;
        if (req.getRole() != null && !req.getRole().isBlank()) {
            try {
                String raw = req.getRole().toUpperCase();
                if (!raw.startsWith("ROLE_")) {
                    raw = "ROLE_" + raw;
                }
                roleName = RoleName.valueOf(raw);
                // Prevent self-registration directly as admin unless seeded
                if (roleName == RoleName.ROLE_ADMIN) {
                    roleName = RoleName.ROLE_MANAGER;
                }
            } catch (IllegalArgumentException ex) {
                throw new ApiException("Invalid role: " + req.getRole());
            }
        }
        final RoleName resolvedRole = roleName;
        Role role = roleRepository.findByName(resolvedRole)
                .orElseGet(() -> roleRepository.save(new Role(resolvedRole)));
        user.addRole(role);

        User saved = userRepository.save(user);
        auditService.log(saved.getUsername(), "USER_REGISTER", "User", saved.getId().toString(), "New user registered");
        return toDto(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword()));
        } catch (BadCredentialsException ex) {
            throw new ApiException("Invalid username or password", HttpStatus.UNAUTHORIZED);
        }
        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));
        if (!user.isEnabled()) {
            throw new ApiException("Account disabled", HttpStatus.FORBIDDEN);
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        auditService.log(user.getUsername(), "USER_LOGIN", "User", user.getId().toString(), "Login successful");
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        String username;
        try {
            username = jwtService.extractUsername(refreshToken);
        } catch (Exception e) {
            throw new ApiException("Invalid refresh token", HttpStatus.UNAUTHORIZED);
        }
        if (!"refresh".equals(jwtService.extractTokenType(refreshToken))) {
            throw new ApiException("Not a refresh token", HttpStatus.UNAUTHORIZED);
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.UNAUTHORIZED));
        if (!jwtService.isTokenValid(refreshToken, username)) {
            throw new ApiException("Refresh token expired", HttpStatus.UNAUTHORIZED);
        }
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        Map<String, Object> claims = Map.of(
                "roles", user.getRoles().stream().map(r -> r.getName().name()).collect(Collectors.toList()),
                "uid", user.getId());
        String access = jwtService.generateAccessToken(user.getUsername(), claims);
        String refresh = jwtService.generateRefreshToken(user.getUsername());
        return AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessExpirationMs() / 1000)
                .user(toDto(user))
                .build();
    }

    public UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .department(user.getDepartment())
                .phone(user.getPhone())
                .enabled(user.isEnabled())
                .roles(user.getRoles().stream().map(r -> r.getName().name()).sorted().toList())
                .build();
    }
}

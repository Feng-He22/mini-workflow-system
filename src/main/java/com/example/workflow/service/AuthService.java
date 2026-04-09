package com.example.workflow.service;

import com.example.workflow.dto.auth.AuthResponse;
import com.example.workflow.dto.auth.LoginRequest;
import com.example.workflow.dto.auth.RegisterRequest;
import com.example.workflow.dto.auth.UserResponse;
import com.example.workflow.entity.AuditAction;
import com.example.workflow.entity.AuditTargetType;
import com.example.workflow.entity.RefreshToken;
import com.example.workflow.entity.User;
import com.example.workflow.entity.UserRole;
import com.example.workflow.exception.UnauthorizedException;
import com.example.workflow.repository.UserRepository;
import com.example.workflow.security.CustomUserDetails;
import com.example.workflow.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuditLogService auditLogService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RefreshTokenService refreshTokenService,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(request.getDisplayName().trim());
        user.setRole(UserRole.USER);
        User savedUser = userRepository.save(user);
        auditLogService.log(savedUser, AuditAction.REGISTER, AuditTargetType.USER, String.valueOf(savedUser.getId()), "User registered", true);
        return buildAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> {
                    auditLogService.log(null, AuditAction.LOGIN, AuditTargetType.AUTH, request.getUsername().trim(), "Login failed for unknown user", false);
                    return new UnauthorizedException("Invalid username or password");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            auditLogService.log(user, AuditAction.LOGIN, AuditTargetType.AUTH, String.valueOf(user.getId()), "Login failed due to invalid password", false);
            throw new UnauthorizedException("Invalid username or password");
        }

        auditLogService.log(user, AuditAction.LOGIN, AuditTargetType.AUTH, String.valueOf(user.getId()), "Login succeeded", true);
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(String refreshTokenValue) {
        RefreshToken currentToken = refreshTokenService.getValidToken(refreshTokenValue);
        User user = currentToken.getUser();
        RefreshToken rotatedToken = refreshTokenService.rotateToken(refreshTokenValue);
        auditLogService.log(user, AuditAction.TOKEN_REFRESH, AuditTargetType.AUTH, String.valueOf(user.getId()), "Access token refreshed", true);
        return buildAuthResponse(user, rotatedToken);
    }

    @Transactional
    public void logout(CustomUserDetails userDetails, String refreshTokenValue) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Current user was not found"));
        refreshTokenService.revokeTokenForUser(refreshTokenValue, user.getId());
        auditLogService.log(user, AuditAction.LOGOUT, AuditTargetType.AUTH, String.valueOf(user.getId()), "User logged out", true);
    }

    public UserResponse getCurrentUser(CustomUserDetails userDetails) {
        User user = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow(() -> new UnauthorizedException("Current user was not found"));
        return toUserResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        RefreshToken refreshToken = refreshTokenService.issueToken(user);
        return buildAuthResponse(user, refreshToken);
    }

    private AuthResponse buildAuthResponse(User user, RefreshToken refreshToken) {
        CustomUserDetails userDetails = new CustomUserDetails(user.getId(), user.getUsername(), user.getPassword(), user.getRole());
        String token = jwtTokenProvider.generateToken(userDetails);
        return new AuthResponse(token, refreshToken.getToken(), "Bearer", jwtTokenProvider.getExpiration(), toUserResponse(user));
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole(), user.getCreatedAt());
    }
}

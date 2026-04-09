package com.example.workflow.controller;

import com.example.workflow.dto.auth.AuthResponse;
import com.example.workflow.dto.auth.LoginRequest;
import com.example.workflow.dto.auth.LogoutRequest;
import com.example.workflow.dto.auth.RefreshTokenRequest;
import com.example.workflow.dto.auth.RegisterRequest;
import com.example.workflow.dto.auth.UserResponse;
import com.example.workflow.dto.common.ApiResponse;
import com.example.workflow.exception.UnauthorizedException;
import com.example.workflow.security.CustomUserDetails;
import com.example.workflow.security.RefreshTokenCookieService;
import com.example.workflow.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth API")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenCookieService refreshTokenCookieService;

    public AuthController(AuthService authService, RefreshTokenCookieService refreshTokenCookieService) {
        this.authService = authService;
        this.refreshTokenCookieService = refreshTokenCookieService;
    }

    @Operation(summary = "Register user")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return buildAuthResponse(HttpStatus.CREATED, "User registered successfully", authService.register(request));
    }

    @Operation(summary = "Login user")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return buildAuthResponse(HttpStatus.OK, "Login successful", authService.login(request));
    }

    @Operation(summary = "Refresh access token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @RequestBody(required = false) RefreshTokenRequest request,
            HttpServletRequest httpServletRequest
    ) {
        return buildAuthResponse(
                HttpStatus.OK,
                "Token refreshed successfully",
                authService.refresh(resolveRefreshToken(request, httpServletRequest))
        );
    }

    @Operation(summary = "Logout user")
    @DeleteMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody(required = false) LogoutRequest request,
            HttpServletRequest httpServletRequest
    ) {
        authService.logout(userDetails, resolveRefreshToken(request, httpServletRequest));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieService.clearCookie().toString())
                .body(ApiResponse.success("Logout successful", null));
    }

    @Operation(summary = "Get current user")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success("Current user loaded", authService.getCurrentUser(userDetails)));
    }

    private ResponseEntity<ApiResponse<AuthResponse>> buildAuthResponse(HttpStatus status, String message, AuthResponse authResponse) {
        String refreshToken = authResponse.getRefreshToken();
        authResponse.setRefreshToken(null);
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieService.createCookie(refreshToken).toString())
                .body(ApiResponse.success(message, authResponse));
    }

    private String resolveRefreshToken(RefreshTokenRequest request, HttpServletRequest httpServletRequest) {
        if (request != null && StringUtils.hasText(request.getRefreshToken())) {
            return request.getRefreshToken().trim();
        }
        return refreshTokenCookieService.extractToken(httpServletRequest)
                .orElseThrow(() -> new UnauthorizedException("Refresh token is required"));
    }

    private String resolveRefreshToken(LogoutRequest request, HttpServletRequest httpServletRequest) {
        if (request != null && StringUtils.hasText(request.getRefreshToken())) {
            return request.getRefreshToken().trim();
        }
        return refreshTokenCookieService.extractToken(httpServletRequest)
                .orElseThrow(() -> new UnauthorizedException("Refresh token is required"));
    }
}

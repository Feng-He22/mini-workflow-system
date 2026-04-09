package com.example.workflow.service;

import com.example.workflow.config.AppProperties;
import com.example.workflow.entity.RefreshToken;
import com.example.workflow.entity.User;
import com.example.workflow.exception.UnauthorizedException;
import com.example.workflow.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpiration;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            AppProperties appProperties
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpiration = appProperties.getJwt().getRefreshExpiration();
    }

    @Transactional
    public RefreshToken issueToken(User user) {
        revokeAllActiveTokens(user.getId());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiresAt(LocalDateTime.now().plus(Duration.ofMillis(refreshExpiration)));
        refreshToken.setRevoked(false);
        return refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public RefreshToken rotateToken(String token) {
        RefreshToken existing = getValidToken(token);
        existing.setRevoked(true);
        refreshTokenRepository.save(existing);
        return issueToken(existing.getUser());
    }

    @Transactional(readOnly = true)
    public RefreshToken getValidToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid"));

        if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Refresh token is expired or revoked");
        }
        return refreshToken;
    }

    @Transactional
    public void revokeTokenForUser(String token, Long userId) {
        RefreshToken refreshToken = getValidToken(token);
        if (!refreshToken.getUser().getId().equals(userId)) {
            throw new UnauthorizedException("Refresh token does not belong to the current user");
        }

        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public void revokeAllActiveTokens(Long userId) {
        refreshTokenRepository.findByUserIdAndRevokedFalse(userId)
                .forEach(token -> token.setRevoked(true));
    }
}

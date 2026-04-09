package com.example.workflow.security;

import com.example.workflow.config.AppProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

@Component
public class RefreshTokenCookieService {

    private final AppProperties appProperties;

    public RefreshTokenCookieService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public ResponseCookie createCookie(String refreshToken) {
        return ResponseCookie.from(getCookieName(), refreshToken)
                .httpOnly(true)
                .secure(appProperties.getSecurity().getRefreshCookie().isSecure())
                .sameSite(appProperties.getSecurity().getRefreshCookie().getSameSite())
                .path("/api/auth")
                .maxAge(Duration.ofMillis(appProperties.getJwt().getRefreshExpiration()))
                .build();
    }

    public ResponseCookie clearCookie() {
        return ResponseCookie.from(getCookieName(), "")
                .httpOnly(true)
                .secure(appProperties.getSecurity().getRefreshCookie().isSecure())
                .sameSite(appProperties.getSecurity().getRefreshCookie().getSameSite())
                .path("/api/auth")
                .maxAge(Duration.ZERO)
                .build();
    }

    public Optional<String> extractToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }

        return Arrays.stream(cookies)
                .filter(cookie -> getCookieName().equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(StringUtils::hasText)
                .findFirst();
    }

    public String getCookieName() {
        return appProperties.getSecurity().getRefreshCookie().getName();
    }
}

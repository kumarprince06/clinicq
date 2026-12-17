package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.config.RefreshTokenProperties;
import com.clinicq.appointment.common.config.WebConfig;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.LoginResult;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * The refresh-token cookie (ADR-013): HttpOnly (JavaScript can't read it), Secure (HTTPS only),
 * SameSite=Strict (never sent by other sites), and only sent to /api/v1/auth.
 */
@Component
public class RefreshCookies {

    public static final String NAME = "clinicq_refresh";
    private static final String PATH = WebConfig.API_PREFIX + "/auth";

    private final Duration ttl;

    public RefreshCookies(RefreshTokenProperties properties) {
        this.ttl = properties.ttl();
    }

    /** The response of a login-like endpoint: the body as JSON, the refresh token as a cookie. */
    public <T> ResponseEntity<ApiResponse<T>> respond(HttpStatus status, LoginResult<T> result, String message) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookie(result.refreshToken(), ttl))
                .body(ApiResponse.ok(result.body(), message));
    }

    /** Tells the browser to delete the cookie (same name and path, Max-Age=0). */
    public String cleared() {
        return cookie("", Duration.ZERO);
    }

    private static String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
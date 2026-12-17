package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.exception.InvalidCredentialsException;
import com.clinicq.appointment.common.security.JwtClaims;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.AcceptInviteRequest;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.LoginRequest;
import com.clinicq.appointment.identity.dto.MeResponse;
import com.clinicq.appointment.identity.dto.RegisterRequest;
import com.clinicq.appointment.identity.dto.SelectClinicRequest;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.service.AuthService;
import com.clinicq.appointment.identity.service.InvitationService;
import com.clinicq.appointment.identity.service.RefreshTokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "Register and log in to get an access token")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    final InvitationService invitationService;
    private final RefreshCookies refreshCookies;

    @Operation(summary = "Create an account", description = "Logs the new user in straight away (account token, no clinics yet).")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return refreshCookies.respond(HttpStatus.CREATED, authService.register(registerRequest), "User created");
    }

    @Operation(summary = "Log in", description = "Returns a clinic token straight away if the person works at exactly one clinic; " + "otherwise an account token plus the list of clinics to pick from. " + "5 wrong passwords lock the account for 15 minutes.")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        return refreshCookies.respond(HttpStatus.OK, authService.login(loginRequest), "User logged in");
    }

    @Operation(summary = "Pick a clinic", description = "Returns a token scoped to that clinic, with your role and permissions there.")
    @PostMapping("/select-clinic")
    public ResponseEntity<ApiResponse<AuthResponse>> selectClinic(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SelectClinicRequest request,
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        return refreshCookies.respond(HttpStatus.OK,
                authService.selectClinic(userId(jwt), request.clinicId(), refreshToken), "Clinic selected");
    }

    @Operation(summary = "Who am I", description = "The logged-in person, the clinic of the current token, and all their clinics.")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me(@AuthenticationPrincipal Jwt jwt) {
        Long clinicId = jwt.hasClaim(JwtClaims.CLINIC_ID)
                ? ((Number) jwt.getClaim(JwtClaims.CLINIC_ID)).longValue() : null;
        Role role = jwt.hasClaim(JwtClaims.ROLE)
                ? Role.valueOf(jwt.getClaimAsString(JwtClaims.ROLE)) : null;
        return ResponseEntity.ok(ApiResponse.ok(authService.me(userId(jwt), clinicId, role)));
    }

    @Operation(summary = "Accept an invitation",
            description = "Sets the password from the invitation link's token and logs the person in. "
                    + "Invalid, expired or already-used links return 422.")
    @PostMapping("/accept-invite")
    public ResponseEntity<ApiResponse<AuthResponse>> acceptInvite(@Valid @RequestBody AcceptInviteRequest request) {
        return refreshCookies.respond(HttpStatus.OK, invitationService.acceptInvitation(request), "Invitation accepted");
    }

    @Operation(summary = "Refresh the access token",
            description = "Uses the clinicq_refresh cookie. Returns a new access token and sets a new cookie; "
                    + "the old refresh token stops working. Missing, expired or reused → 401 (log in again).")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw new InvalidCredentialsException(RefreshTokenService.LOG_IN_AGAIN);
        }
        return refreshCookies.respond(HttpStatus.OK, authService.refresh(refreshToken), "Token refreshed");
    }

    @Operation(summary = "Log out", description = "Ends this login (its refresh tokens stop working) and deletes the cookie.")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookies.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, refreshCookies.cleared()).build();
    }

    /** "sub" holds the user id (see TokenService.baseClaims). */
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

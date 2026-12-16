package com.clinicq.appointment.identity.controller;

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
import com.clinicq.appointment.identity.service.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    @Operation(summary = "Create an account", description = "Logs the new user in straight away (account token, no clinics yet).")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        AuthResponse registered = authService.register(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(registered, "User created"));
    }

    @Operation(summary = "Log in", description = "Returns a clinic token straight away if the person works at exactly one clinic; " + "otherwise an account token plus the list of clinics to pick from. " + "5 wrong passwords lock the account for 15 minutes.")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse login = authService.login(loginRequest);
        return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(login, "User logged in"));
    }

    @Operation(summary = "Pick a clinic", description = "Returns a token scoped to that clinic, with your role and permissions there.")
    @PostMapping("/select-clinic")
    public ResponseEntity<ApiResponse<AuthResponse>> selectClinic(@AuthenticationPrincipal Jwt jwt,
                                                                  @Valid @RequestBody SelectClinicRequest request) {
        AuthResponse response = authService.selectClinic(userId(jwt), request.clinicId());
        return ResponseEntity.ok(ApiResponse.ok(response, "Clinic selected"));
    }

    @Operation(summary = "Who am I", description = "The logged-in person, the clinic of the current token, and all their clinics.")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me(@AuthenticationPrincipal Jwt jwt) {
        Long clinicId = jwt.hasClaim(TokenService.CLAIM_CLINIC_ID)
                ? ((Number) jwt.getClaim(TokenService.CLAIM_CLINIC_ID)).longValue() : null;
        Role role = jwt.hasClaim(TokenService.CLAIM_ROLE)
                ? Role.valueOf(jwt.getClaimAsString(TokenService.CLAIM_ROLE)) : null;
        return ResponseEntity.ok(ApiResponse.ok(authService.me(userId(jwt), clinicId, role)));
    }

    @Operation(summary = "Accept an invitation",
            description = "Sets the password from the invitation link's token and logs the person in. "
                    + "Invalid, expired or already-used links return 422.")
    @PostMapping("/accept-invite")
    public ResponseEntity<ApiResponse<AuthResponse>> acceptInvite(@Valid @RequestBody AcceptInviteRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(invitationService.acceptInvitation(request), "Invitation accepted"));
    }

    /** "sub" holds the user id (see TokenService.baseClaims). */
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}

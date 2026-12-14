package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.LoginRequest;
import com.clinicq.appointment.identity.dto.RegisterRequest;
import com.clinicq.appointment.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    @Operation(summary = "Create an account", description = "Logs the new user in straight away (account token, no clinics yet).")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        AuthResponse registered = authService.register(registerRequest);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(registered, "User created"));
    }

    @Operation(summary = "Log in",
            description = "Returns a clinic token straight away if the person works at exactly one clinic; "
                    + "otherwise an account token plus the list of clinics to pick from. "
                    + "5 wrong passwords lock the account for 15 minutes.")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse login = authService.login(loginRequest);
        return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(login, "User logged in"));
    }
}

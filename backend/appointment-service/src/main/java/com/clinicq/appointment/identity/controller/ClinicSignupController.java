package com.clinicq.appointment.identity.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.identity.dto.ClinicSignupRequest;
import com.clinicq.appointment.identity.dto.ClinicSignupResponse;
import com.clinicq.appointment.identity.service.ClinicSignupService;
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

@Tag(name = "Clinics", description = "Register and log in Clinic to get an access token")
@RestController
@RequestMapping("/clinics")
@RequiredArgsConstructor
public class ClinicSignupController {

    private final ClinicSignupService clinicSignupService;

    @Operation(summary = "Sign up a clinic",
            description = "Creates the clinic, its first admin account and default role permissions together, "
                    + "and logs the admin in to the new clinic. Booking-policy fields are optional "
                    + "(defaults: UTC, 08:00, 7 days).")
    @PostMapping
    public ResponseEntity<ApiResponse<ClinicSignupResponse>> signup(@Valid @RequestBody ClinicSignupRequest request) {
        ClinicSignupResponse response = clinicSignupService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Clinic created"));
    }
}

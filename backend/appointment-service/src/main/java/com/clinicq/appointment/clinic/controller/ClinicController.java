package com.clinicq.appointment.clinic.controller;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.dto.UpdateBookingPolicyRequest;
import com.clinicq.appointment.clinic.dto.UpdateClinicRequest;
import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Clinics", description = "Sign up, find and update clinics and their booking policy")
@RestController
@RequestMapping("/clinics")
@RequiredArgsConstructor
public class ClinicController {

    private final ClinicService clinicService;

    @Operation(summary = "Get a clinic by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClinicResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(clinicService.getById(id)));
    }

    @Operation(summary = "Search clinics", description = "Filter by city (case-insensitive); area is only applied together with a city.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ClinicResponse>>> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ){
        return ResponseEntity.ok(ApiResponse.ok(clinicService.search(city, area, pageable)));
    }

    @Operation(summary = "Update a clinic's name, area and city")
    @RequiresPermission(Permission.CLINIC_SETTINGS_UPDATE)
    @PutMapping("/{clinicId}")
    public ResponseEntity<ApiResponse<ClinicResponse>> updateDetails(
            @PathVariable Long clinicId,
            @Valid @RequestBody UpdateClinicRequest request) {

        ClinicResponse updated = clinicService.updateDetails(clinicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Clinic updated"));
    }

    @Operation(summary = "Replace a clinic's booking policy",
            description = "Timezone (IANA id, e.g. Asia/Kolkata), daily slot release time and booking window "
                    + "in days (1-60). All three are required. An unknown timezone returns 422.")
    @RequiresPermission(Permission.CLINIC_SETTINGS_UPDATE)
    @PutMapping("/{clinicId}/booking-policy")
    public ResponseEntity<ApiResponse<ClinicResponse>> updateBookingPolicy(
            @PathVariable Long clinicId,
            @Valid @RequestBody UpdateBookingPolicyRequest request) {

        ClinicResponse updated = clinicService.updateBookingPolicy(clinicId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Booking policy updated"));
    }
}

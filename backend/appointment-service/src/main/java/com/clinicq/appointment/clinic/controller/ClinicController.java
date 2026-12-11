package com.clinicq.appointment.clinic.controller;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.dto.CreateClinicRequest;
import com.clinicq.appointment.clinic.dto.UpdateBookingPolicyRequest;
import com.clinicq.appointment.clinic.dto.UpdateClinicRequest;
import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.common.web.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clinics")
@RequiredArgsConstructor
public class ClinicController {

    private final ClinicService clinicService;

    @PostMapping
    public ResponseEntity<ApiResponse<ClinicResponse>> create(@Valid @RequestBody CreateClinicRequest request) {
        ClinicResponse created = clinicService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Clinic created"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ClinicResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(clinicService.getById(id)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ClinicResponse>>> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String area,
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    ){
        return ResponseEntity.ok(ApiResponse.ok(clinicService.search(city, area, pageable)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClinicResponse>> updateDetails(
            @PathVariable Long id,
            @Valid @RequestBody UpdateClinicRequest request) {

        ClinicResponse updated = clinicService.updateDetails(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Clinic updated"));
    }

    @PutMapping("/{id}/booking-policy")
    public ResponseEntity<ApiResponse<ClinicResponse>> updateBookingPolicy(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBookingPolicyRequest request) {

        ClinicResponse updated = clinicService.updateBookingPolicy(id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Booking policy updated"));
    }
}

package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.common.web.PageResponse;
import com.clinicq.appointment.doctor.dto.CreateDoctorRequest;
import com.clinicq.appointment.doctor.dto.DoctorResponse;
import com.clinicq.appointment.doctor.dto.UpdateDoctorRequest;
import com.clinicq.appointment.doctor.enums.Specialty;
import com.clinicq.appointment.doctor.service.DoctorService;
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
@RequestMapping("/clinics/{clinicId}/doctors")
@RequiredArgsConstructor
public class DoctorController {
    private final DoctorService doctorService;

    @PostMapping
    public ResponseEntity<ApiResponse<DoctorResponse>> create(
            @PathVariable Long clinicId,
            @Valid @RequestBody CreateDoctorRequest request) {

        DoctorResponse created = doctorService.create(clinicId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Doctor added"));
    }

    @GetMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorResponse>> getById(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.getById(clinicId, doctorId)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<DoctorResponse>>> list(
            @PathVariable Long clinicId,
            @RequestParam(required = false) Specialty specialty,
            @RequestParam(defaultValue = "true") boolean active,
            @PageableDefault(size = 20, sort = "lastName") Pageable pageable
    ) {

        return ResponseEntity.ok(ApiResponse.ok(doctorService.list(clinicId, specialty, active, pageable)));
    }

    @PutMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorResponse>> update(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @Valid @RequestBody UpdateDoctorRequest request
    ) {
        DoctorResponse updated = doctorService.update(clinicId, doctorId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Doctor updated"));
    }

    @PostMapping("/{doctorId}/deactivate")
    public ResponseEntity<ApiResponse<DoctorResponse>> deactivate(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.deactivate(clinicId, doctorId), "Doctor deactivated"));
    }

    @PostMapping("/{doctorId}/activate")
    public ResponseEntity<ApiResponse<DoctorResponse>> activate(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.activate(clinicId, doctorId), "Doctor activated"));
    }
}

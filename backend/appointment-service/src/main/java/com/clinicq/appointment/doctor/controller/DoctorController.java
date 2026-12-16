package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.security.ClinicAccess;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.common.security.RequiresPermission;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.common.web.PageResponse;
import com.clinicq.appointment.doctor.dto.CreateDoctorRequest;
import com.clinicq.appointment.doctor.dto.DoctorResponse;
import com.clinicq.appointment.doctor.dto.UpdateDoctorRequest;
import com.clinicq.appointment.doctor.enums.Specialty;
import com.clinicq.appointment.doctor.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

import static com.clinicq.appointment.common.security.Permission.DOCTOR_READ;

@Tag(name = "Doctors", description = "Doctors of a clinic: add, list, update, activate and deactivate")
@RestController
@RequestMapping("/clinics/{clinicId}/doctors")
@RequiredArgsConstructor
public class DoctorController {
    private final DoctorService doctorService;
    private final ClinicAccess clinicAccess;      // add to the fields

    @Operation(summary = "Add a doctor to a clinic",
            description = "defaultConsultMinutes is optional (1-120, default 10). New doctors are active.")
    @RequiresPermission(Permission.DOCTOR_CREATE)
    @PostMapping
    public ResponseEntity<ApiResponse<DoctorResponse>> create(
            @PathVariable Long clinicId,
            @Valid @RequestBody CreateDoctorRequest request) {

        DoctorResponse created = doctorService.create(clinicId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Doctor added"));
    }

    @Operation(summary = "Get a doctor",
            description = "A doctor from another clinic returns 404, as if it didn't exist.")
    @GetMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorResponse>> getById(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.getById(clinicId, doctorId)));
    }

    @Operation(summary = "List a clinic's doctors",
            description = "Active doctors by default (active=false lists inactive ones). "
                    + "Optional specialty filter. Sorted by last name by default.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<DoctorResponse>>> list(
            @PathVariable Long clinicId,
            @RequestParam(required = false) Specialty specialty,
            @RequestParam(defaultValue = "true") boolean active,
            @PageableDefault(size = 20, sort = "lastName") Pageable pageable
    ) {
        if (!active) {
            clinicAccess.require(clinicId, DOCTOR_READ);     // inactive doctors are a staff view
        }
        return ResponseEntity.ok(ApiResponse.ok(doctorService.list(clinicId, specialty, active, pageable)));
    }


    @Operation(summary = "Update a doctor",
            description = "Full replace: all fields, including defaultConsultMinutes, are required.")
    @RequiresPermission(Permission.DOCTOR_UPDATE)
    @PutMapping("/{doctorId}")
    public ResponseEntity<ApiResponse<DoctorResponse>> update(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @Valid @RequestBody UpdateDoctorRequest request
    ) {
        DoctorResponse updated = doctorService.update(clinicId, doctorId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Doctor updated"));
    }

    @Operation(summary = "Deactivate a doctor",
            description = "Hides the doctor from the default list. Calling it again is safe (idempotent).")
    @RequiresPermission(Permission.DOCTOR_ACTIVATE)
    @PostMapping("/{doctorId}/deactivate")
    public ResponseEntity<ApiResponse<DoctorResponse>> deactivate(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.deactivate(clinicId, doctorId), "Doctor deactivated"));
    }

    @Operation(summary = "Activate a doctor", description = "Calling it again is safe (idempotent).")
    @RequiresPermission(Permission.DOCTOR_ACTIVATE)
    @PostMapping("/{doctorId}/activate")
    public ResponseEntity<ApiResponse<DoctorResponse>> activate(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(doctorService.activate(clinicId, doctorId), "Doctor activated"));
    }
}

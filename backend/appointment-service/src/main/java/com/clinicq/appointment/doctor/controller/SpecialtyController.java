package com.clinicq.appointment.doctor.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.doctor.dto.SpecialtyOption;
import com.clinicq.appointment.doctor.enums.Specialty;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@Tag(name = "Specialties")
@RestController
@RequestMapping("/specialties")
public class SpecialtyController {

    // The enum never changes at runtime, so build the list once
    private static final List<SpecialtyOption> OPTIONS = Arrays.stream(Specialty.values())
            .map(SpecialtyOption::from)
            .toList();

    @Operation(summary = "List specialties",
            description = "Every specialty a doctor can have, in display order: the code to send and the name to show.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<SpecialtyOption>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(OPTIONS));
    }
}
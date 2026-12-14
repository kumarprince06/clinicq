package com.clinicq.appointment.slot.controller;

import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.slot.dto.DaySlotsResponse;
import com.clinicq.appointment.slot.service.SlotQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Slots", description = "Bookable time slots generated from doctors' weekly schedules")
@RestController
@RequiredArgsConstructor
@RequestMapping("/clinics/{clinicId}/doctors/{doctorId}/slots")
public class SlotController {

    private final SlotQueryService slotQueryService;

    @Operation(summary = "Bookable slots for a date",
            description = "Only slots that are available, released and not started yet. Times are in the clinic's "
                    + "timezone. Before the date's release time, slots is empty and releasesAt says when it opens.")
    @GetMapping
    public ResponseEntity<ApiResponse<DaySlotsResponse>> forDate(
            @PathVariable Long clinicId,
            @PathVariable Long doctorId,
            @RequestParam LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(slotQueryService.forDate(clinicId, doctorId, date)));
    }
}
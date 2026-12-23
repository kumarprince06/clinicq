package com.clinicq.appointment.booking.controller;

import com.clinicq.appointment.booking.dto.MyAppointmentResponse;
import com.clinicq.appointment.booking.service.BookingService;
import com.clinicq.appointment.common.web.ApiResponse;
import com.clinicq.appointment.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Booking")
@RestController
@RequestMapping("/me/appointments")
@RequiredArgsConstructor
public class MyAppointmentsController {

    private final BookingService bookingService;

    @Operation(summary = "My appointments", description = "Every clinic, newest first.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<MyAppointmentResponse>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(hidden = true) @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.myAppointments(Long.parseLong(jwt.getSubject()), pageable)));
    }
}
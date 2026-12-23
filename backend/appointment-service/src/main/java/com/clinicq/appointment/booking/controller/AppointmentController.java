package com.clinicq.appointment.booking.controller;

import com.clinicq.appointment.booking.dto.AppointmentResponse;
import com.clinicq.appointment.booking.dto.BookRequest;
import com.clinicq.appointment.booking.service.BookingService;
import com.clinicq.appointment.common.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Booking")
@RestController
@RequestMapping("/clinics/{clinicId}/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final BookingService bookingService;

    @Operation(summary = "Confirm your hold as an appointment",
            description = "Needs an Idempotency-Key. 409 if your hold expired or the slot isn't yours; "
                    + "422 if you already see this doctor that day or have 3 upcoming appointments.")
    @PostMapping
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirm(@PathVariable long clinicId,
                                                                    @Valid @RequestBody BookRequest request,
                                                                    @AuthenticationPrincipal Jwt jwt) {
        AppointmentResponse appointment = bookingService.confirm(clinicId, request.slotId(),
                Long.parseLong(jwt.getSubject()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(appointment, "Appointment booked. Pay at the clinic."));
    }

    @Operation(summary = "Cancel your appointment",
            description = "Until 2 hours before it starts (422 after). Cancelling twice is fine (204). "
                    + "404 if it isn't yours.")
    @DeleteMapping("/{appointmentId}")
    public ResponseEntity<Void> cancel(@PathVariable long clinicId, @PathVariable long appointmentId,
                                       @AuthenticationPrincipal Jwt jwt) {
        bookingService.cancel(clinicId, appointmentId, Long.parseLong(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }
}
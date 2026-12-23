package com.clinicq.appointment.booking.controller;

import com.clinicq.appointment.booking.dto.HoldRequest;
import com.clinicq.appointment.booking.dto.HoldResponse;
import com.clinicq.appointment.booking.service.HoldService;
import com.clinicq.appointment.common.web.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/clinics/{clinicId}/holds")
@RequiredArgsConstructor
public class HoldController {

    private final HoldService holdService;

    @Operation(summary = "Hold a slot for 5 minutes",
            description = "Any signed-in person. Holding a new slot releases your previous hold. "
                    + "409 if the slot is taken, not released yet, already started, or its doctor is inactive.")
    @PostMapping
    public ResponseEntity<ApiResponse<HoldResponse>> hold(@PathVariable long clinicId,
                                                            @Valid @RequestBody HoldRequest request,
                                                            @AuthenticationPrincipal Jwt jwt) {
        HoldResponse hold = holdService.hold(clinicId, request.slotId(), Long.parseLong(jwt.getSubject()));
        return ResponseEntity.ok(ApiResponse.ok(hold, "Slot held for 5 minutes. Confirm to book it."));
    }

    @Operation(summary = "Release your hold", description = "Frees the slot if you hold it. Always 204.")
    @DeleteMapping("/{slotId}")
    public ResponseEntity<Void> release(@PathVariable long clinicId, @PathVariable long slotId,
                                        @AuthenticationPrincipal Jwt jwt) {
        holdService.release(clinicId, slotId, Long.parseLong(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

}

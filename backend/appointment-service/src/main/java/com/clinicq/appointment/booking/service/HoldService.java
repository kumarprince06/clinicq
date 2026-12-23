package com.clinicq.appointment.booking.service;

import com.clinicq.appointment.booking.dto.HoldResponse;
import com.clinicq.appointment.common.exception.ConflictException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.slot.entity.Slot;
import com.clinicq.appointment.slot.enums.SlotStatus;
import com.clinicq.appointment.slot.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class HoldService {

    public static final Duration HOLD_DURATION = Duration.ofMinutes(5);

    public static final String TAKEN = "This slot was just taken. Please choose another.";

    private final SlotRepository slotRepository;
    private final Clock clock;

    @Transactional
    public HoldResponse hold(long clinincId,  long slotId, long patientId) {

        Instant now = clock.instant();

        if (slotRepository.tryHold(slotId, clinincId, patientId, now, now.plus(HOLD_DURATION)) == 0){
            return alreadyMineOrFail(clinincId, slotId, patientId, now);
        }

        slotRepository.releaseOtherHolds(patientId, slotId); // only after the new hold succeeded
        return HoldResponse.from(slotRepository.findById(slotId).orElseThrow());
    }

    @Transactional
    public void release(long clinicId, long slotId, long patientId) {
        // Nothing of theirs to free is fine: releasing twice, or after expiry, is not an error
        slotRepository.releaseHold(slotId, clinicId, patientId);
    }

    /**
     * The update matched no row. Work out why, so the person gets a message they can act on.
     * A second tap on a slot they already hold returns their hold unchanged (it is not extended).
     */
    private HoldResponse alreadyMineOrFail(long clinicId, long slotId, long patientId, Instant now) {
        Slot slot = slotRepository.findById(slotId)
                .filter(s -> s.getClinicId().equals(clinicId))       // another clinic's slot looks like no slot
                .orElseThrow(() -> new NotFoundException("Slot not found", slotId));

        boolean mine = slot.getStatus() == SlotStatus.HELD
                && Long.valueOf(patientId).equals(slot.getHeldBy())
                && slot.getHoldExpiresAt().isAfter(now);
        if (mine) {
            return HoldResponse.from(slot);
        }
        if (!slotRepository.isDoctorActive(slotId).orElse(false)) {
            throw new ConflictException("This doctor isn't taking bookings right now.");
        }
        if (!slot.isReleased(now)) {
            throw new ConflictException("Booking for this slot hasn't opened yet. Please try again when it opens.");
        }
        if (!slot.getStartsAt().isAfter(now)) {
            throw new ConflictException("This slot has already started. Please choose a later one.");
        }
        throw new ConflictException(TAKEN);
    }

}

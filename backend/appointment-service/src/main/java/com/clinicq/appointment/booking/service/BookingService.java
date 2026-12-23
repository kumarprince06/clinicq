package com.clinicq.appointment.booking.service;

import com.clinicq.appointment.booking.dto.AppointmentResponse;
import com.clinicq.appointment.booking.dto.MyAppointmentResponse;
import com.clinicq.appointment.booking.entity.Appointment;
import com.clinicq.appointment.booking.repository.AppointmentRepository;
import com.clinicq.appointment.clinic.repository.ClinicRepository;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.ConflictException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.common.web.PageResponse;
import com.clinicq.appointment.slot.entity.Slot;
import com.clinicq.appointment.slot.enums.SlotStatus;
import com.clinicq.appointment.slot.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class BookingService {

    /** ADR-015: stops one account from hoarding slots. */
    public static final int MAX_UPCOMING = 3;

    public static final String HOLD_GONE = "Your hold on this slot has expired. Please hold it again.";

    private final SlotRepository slotRepository;
    private final AppointmentRepository appointmentRepository;
    private final ClinicRepository clinicRepository;
    private final Clock clock;

    @Transactional
    public AppointmentResponse confirm(long clinicId, long slotId, long patientId) {
        Instant now = clock.instant();
        Slot slot = slotRepository.findById(slotId)
                .filter(s -> s.getClinicId().equals(clinicId))
                .orElseThrow(() -> new NotFoundException("Slot not found", slotId));

        checkBookingRules(slot, patientId, now);

        if (slotRepository.markBooked(slotId, clinicId, patientId, now) == 0) {
            throw new ConflictException(slot.getStatus() == SlotStatus.BOOKED
                    ? "This slot is already booked. Please choose another."
                    : HOLD_GONE);
        }

        try {
            Appointment appointment = appointmentRepository.saveAndFlush(Appointment.book(slot, patientId));
            return AppointmentResponse.from(appointment);
        } catch (DataIntegrityViolationException e) {
            // uq_appointments_live_slot: should never happen after markBooked, but the database has the last word
            throw new ConflictException("This slot is already booked. Please choose another.");
        }
    }

    private void checkBookingRules(Slot slot, long patientId, Instant now) {
        ZoneId zone = ZoneId.of(clinicRepository.findById(slot.getClinicId()).orElseThrow().getTimezone());
        ZonedDateTime dayStart = slot.getStartsAt().atZone(zone).toLocalDate().atStartOfDay(zone);

        long sameDoctorSameDay = appointmentRepository.countLiveWithDoctorBetween(
                patientId, slot.getDoctorId(), dayStart.toInstant(), dayStart.plusDays(1).toInstant());
        if (sameDoctorSameDay > 0) {
            throw new BusinessException("You already have an appointment with this doctor on that day.");
        }
        if (appointmentRepository.countUpcomingLive(patientId, now) >= MAX_UPCOMING) {
            throw new BusinessException("You can have at most " + MAX_UPCOMING
                    + " upcoming appointments. Cancel one to book another.");
        }
    }

    @Transactional
    public void cancel(long clinicId, long appointmentId, long patientId) {
        Appointment appointment = appointmentRepository.findByIdAndClinicIdAndPatientId(appointmentId, clinicId, patientId)
                .orElseThrow(() -> new NotFoundException("Appointment not found", appointmentId));

        if (appointment.cancel(clock.instant())) {          // dirty checking saves the status change
            slotRepository.freeBooked(appointment.getSlotId());
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<MyAppointmentResponse> myAppointments(long patientId, Pageable pageable) {
        return PageResponse.from(appointmentRepository.findMine(patientId, pageable), Function.identity());
    }
}
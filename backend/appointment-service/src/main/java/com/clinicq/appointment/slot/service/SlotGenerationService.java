package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.entity.Leave;
import com.clinicq.appointment.doctor.entity.Schedule;
import com.clinicq.appointment.doctor.service.DoctorService;
import com.clinicq.appointment.doctor.service.LeaveService;
import com.clinicq.appointment.doctor.service.ScheduleService;
import com.clinicq.appointment.slot.entity.Slot;
import com.clinicq.appointment.slot.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class SlotGenerationService {

    // inject: SlotRepository, ClinicService, DoctorService, ScheduleService, LeaveService
    private final SlotRepository slotRepository;
    private final ClinicService clinicService;
    private final ScheduleService scheduleService;
    private final DoctorService doctorService;
    private final LeaveService leaveService;

    /**
     * Generates slots for every active doctor of the clinic, today .. today + window. Returns how many were new.
     */
    public int generateForClinic(Long clinicId) {
        ClinicResponse clinic = clinicService.getById(clinicId);
        LocalDate from = clinicService.today(clinicId);
        LocalDate to = from.plusDays(clinic.bookingWindowDays());

        int total = 0;

        for (Doctor doctor : doctorService.findActive(clinicId)) {
            total += generateForDoctor(clinic, doctor.getId(), from, to);
        }

        return total;
    }

    /**
     * One doctor, a date range (inclusive). Returns how many were new.
     */
    public int generateForDoctor(ClinicResponse clinic, Long doctorId, LocalDate from, LocalDate to) {

        // Load once for the whole range, not once per date
        List<Schedule> blocks = scheduleService.findBlocks(doctorId);
        List<Leave> leaves = leaveService.findOverlapping(doctorId, from, to);
        ZoneId zone = ZoneId.of(clinic.timezone());

        int inserted = 0;
        for (LocalDate date : from.datesUntil(to.plusDays(1)).toList()) {
            List<Slot> slots = SlotGenerator.generateSlots(clinic.id(), doctorId, date, blocks, leaves, zone, clinic.releaseTime(), clinic.bookingWindowDays());

            for (Slot slot : slots) {
                // Idempotent: an existing slot at the same start time is skipped (returns 0)
                inserted += slotRepository.insertIfAbsent(
                        slot.getClinicId(), slot.getDoctorId(),
                        slot.getStartsAt(), slot.getEndsAt(),
                        slot.getStatus().name(), slot.getReleasedAt()
                );
            }
        }

        return inserted;
    }
}

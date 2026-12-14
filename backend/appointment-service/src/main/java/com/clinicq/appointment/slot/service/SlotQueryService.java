package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.service.DoctorService;
import com.clinicq.appointment.slot.dto.DaySlotsResponse;
import com.clinicq.appointment.slot.entity.Slot;
import com.clinicq.appointment.slot.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SlotQueryService {

    private final SlotRepository slotRepository;
    private final ClinicService clinicService;
    private final DoctorService doctorService;

    /** Slots a patient can book right now for one doctor on one date (in the clinic's timezone). */
    public DaySlotsResponse forDate(Long clinicId, Long doctorId, LocalDate date) {
        Doctor doctor = doctorService.loadForClinic(clinicId, doctorId);   // 404s + tenant check
        ClinicResponse clinic = clinicService.getById(clinicId);
        ZoneId zone = ZoneId.of(clinic.timezone());
        Instant now = Instant.now();

        // The clinic's whole day as a half-open range [midnight, next midnight)
        Instant from = date.atStartOfDay(zone).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();

        Instant releasesAt = SlotGenerator.releaseMoment(date, zone, clinic.releaseTime(), clinic.bookingWindowDays());
        boolean released = !now.isBefore(releasesAt);

        List<Slot> slots = (doctor.isActive() && released)
                ? slotRepository.findBookable(doctorId, from, to, now)
                : List.of();

        return DaySlotsResponse.of(doctorId, date, zone, released, releasesAt, slots);
    }
}
package com.clinicq.appointment.doctor.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.doctor.dto.CreateLeaveRequest;
import com.clinicq.appointment.doctor.dto.LeaveListResponse;
import com.clinicq.appointment.doctor.dto.LeaveResponse;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.entity.Leave;
import com.clinicq.appointment.doctor.repository.LeaveRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaveService {

    private final LeaveRepository leaveRepository;
    private final ClinicService clinicService;
    private final DoctorService doctorService;

    @Transactional
    public LeaveResponse create(Long clinicId, Long doctorId, CreateLeaveRequest request) {
        Doctor doctor = doctorService.loadForClinic(clinicId, doctorId);   // 404s + tenant check
        LocalDate today = clinicService.today(clinicId);                    // "today" in the clinic's timezone

        if (request.toDate().isBefore(today)) {
            throw new BusinessException("Leave cannot end in the past (today is %s)".formatted(today));
        }

        // Constructor rejects fromDate after toDate (IllegalArgumentException → 422)
        Leave leave = new Leave(doctor, request.fromDate(), request.toDate(), request.reason());

        // Overlap: existing.from <= new.to AND existing.to >= new.from (note: toDate first)
        if (leaveRepository.existsByDoctorIdAndFromDateLessThanEqualAndToDateGreaterThanEqual(
                doctorId, leave.getToDate(), leave.getFromDate())) {
            throw new BusinessException("Doctor already has a leave between %s and %s"
                    .formatted(leave.getFromDate(), leave.getToDate()));
        }

        return LeaveResponse.from(leaveRepository.save(leave));
    }

    public LeaveListResponse listUpcoming(Long clinicId, Long doctorId) {
        doctorService.loadForClinic(clinicId, doctorId);   // result not needed: 404s + tenant check
        LocalDate today = clinicService.today(clinicId);

        // Upcoming = not ended yet (future + ongoing), sorted by fromDate in the query
        return LeaveListResponse.of(doctorId,
                leaveRepository.findByDoctorIdAndToDateGreaterThanEqualOrderByFromDateAsc(doctorId, today));
    }

    @Transactional
    public void cancel(Long clinicId, Long doctorId, Long leaveId) {
        doctorService.loadForClinic(clinicId, doctorId);   // result not needed: 404s + tenant check

        // Scoped to the doctor: another doctor's leave id is "not found"
        Leave leave = leaveRepository.findByIdAndDoctorId(leaveId, doctorId)
                .orElseThrow(() -> new NotFoundException("Leave", leaveId));

        if (leave.getToDate().isBefore(clinicService.today(clinicId))) {
            throw new BusinessException("Leave already ended on %s and cannot be cancelled"
                    .formatted(leave.getToDate()));
        }

        leaveRepository.delete(leave);
    }

    /** A doctor's leaves that touch [from, to], for slot generation. */
    public List<Leave> findOverlapping(Long doctorId, LocalDate from, LocalDate to) {
        return leaveRepository.findByDoctorIdAndFromDateLessThanEqualAndToDateGreaterThanEqual(doctorId, to, from);
    }
}

package com.clinicq.appointment.doctor.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.common.web.PageResponse;
import com.clinicq.appointment.doctor.dto.CreateDoctorRequest;
import com.clinicq.appointment.doctor.dto.DoctorResponse;
import com.clinicq.appointment.doctor.dto.UpdateDoctorRequest;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.enums.Specialty;
import com.clinicq.appointment.doctor.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Use cases for a clinic's doctors. Every lookup is scoped to the clinic in the URL,
 * so a doctor from another clinic is simply "not found".
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final ClinicService clinicService;

    /**
     * Adds a doctor to a clinic. Consult minutes are optional and default to 10.
     */
    @Transactional
    public DoctorResponse create(Long clinicId, CreateDoctorRequest request) {

        clinicService.ensureExists(clinicId);

        Doctor doctor = new Doctor(clinicId, request.firstName(), request.lastName(), request.specialty());

        if (request.defaultConsultMinutes() != null) {
            doctor.changeConsultMinutes(request.defaultConsultMinutes());
        }

        return DoctorResponse.from(doctorRepository.save(doctor));

    }

    /**
     * Returns one doctor of the clinic, or 404.
     */
    public DoctorResponse getById(Long clinicId, Long doctorId) {
        return DoctorResponse.from(findOrThrow(clinicId, doctorId));
    }

    /**
     * Paged list of the clinic's doctors, optionally filtered by specialty.
     */
    public PageResponse<DoctorResponse> list(Long clinicId, Specialty specialty, boolean active, Pageable pageable) {
        clinicService.ensureExists(clinicId);

        Page<Doctor> page = (specialty == null)
                ? doctorRepository.findByClinicIdAndActive(clinicId, active, pageable)
                : doctorRepository.findByClinicIdAndSpecialtyAndActive(clinicId, specialty, active, pageable);

        return PageResponse.from(page, DoctorResponse::from);
    }

    /**
     * Replaces the doctor's profile and consult length.
     */
    @Transactional
    public DoctorResponse update(Long clinicId, Long doctorId, UpdateDoctorRequest request) {
        Doctor doctor = findOrThrow(clinicId, doctorId);
        doctor.updateProfile(request.firstName(), request.lastName(), request.specialty());
        doctor.changeConsultMinutes(request.defaultConsultMinutes());
        // No save(): the doctor is managed, so dirty checking issues the UPDATE at commit
        return DoctorResponse.from(doctor);
    }

    /**
     * Soft-deletes the doctor: hidden from patients, history kept. Safe to call twice.
     */
    @Transactional
    public DoctorResponse deactivate(Long clinicId, Long doctorId) {
        Doctor doctor = findOrThrow(clinicId, doctorId);
        doctor.deactivate();
        return DoctorResponse.from(doctor);
    }

    /**
     * Makes the doctor bookable again. Safe to call twice.
     */
    @Transactional
    public DoctorResponse activate(Long clinicId, Long doctorId) {
        Doctor doctor = findOrThrow(clinicId, doctorId);
        doctor.activate();
        return DoctorResponse.from(doctor);
    }

    /**
     * Tenant-checked lookup for other services in the doctor feature (schedules, leaves).
     * Returns the entity, so it must not leave the service layer.
     */
    public Doctor loadForClinic(Long clinicId, Long doctorId) {
        return findOrThrow(clinicId, doctorId);
    }

    private Doctor findOrThrow(Long clinicId, Long doctorId) {
        clinicService.ensureExists(clinicId);

        return doctorRepository.findByIdAndClinicId(doctorId, clinicId).orElseThrow(() -> new NotFoundException("Doctor", doctorId));
    }

    /** Active doctors of a clinic, for slot generation. */
    public List<Doctor> findActive(Long clinicId) {
        return doctorRepository.findByClinicIdAndActiveTrue(clinicId);
    }
}

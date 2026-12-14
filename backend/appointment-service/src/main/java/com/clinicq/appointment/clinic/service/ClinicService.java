package com.clinicq.appointment.clinic.service;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.dto.CreateClinicRequest;
import com.clinicq.appointment.clinic.dto.UpdateBookingPolicyRequest;
import com.clinicq.appointment.clinic.dto.UpdateClinicRequest;
import com.clinicq.appointment.clinic.entity.Clinic;
import com.clinicq.appointment.clinic.repository.ClinicRepository;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Use cases for managing clinics: onboarding, lookup, search and settings.
 * Read-only by default; write methods opt in to a read-write transaction.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClinicService {

    private final ClinicRepository clinicRepository;

    /**
     * Creates a clinic. Booking-policy fields are optional; any that are
     * omitted keep the entity defaults (UTC, 08:00, 7 days).
     */
    @Transactional
    public ClinicResponse create(CreateClinicRequest request) {
        Clinic clinic = new Clinic(request.name(), request.area(), request.city());

        boolean policySent = request.timezone() != null
                || request.releaseTime() != null
                || request.bookingWindowDays() != null;

        if (policySent) {
            // Fill unsent fields with the current defaults so the policy is always applied as a whole
            clinic.updateBookingPolicy(
                    request.timezone() != null ? validTimezone(request.timezone()) : clinic.getTimezone(),
                    request.releaseTime() != null ? request.releaseTime() : clinic.getReleaseTime(),
                    request.bookingWindowDays() != null ? request.bookingWindowDays() : clinic.getBookingWindowDays()
            );
        }

        Clinic createdClinic = clinicRepository.save(clinic);
        return ClinicResponse.from(createdClinic);
    }

    /** Returns a clinic by id, or 404 if it doesn't exist. */
    public ClinicResponse getById(Long id) {
        return ClinicResponse.from(findOrThrow(id));
    }


    /**
     * Paged clinic search. Area is only applied together with a city,
     * because area names repeat across cities.
     */
    public PageResponse<ClinicResponse> search(String city, String area, Pageable pageable) {

        Page<Clinic> page;
        if (city == null || city.isBlank()) {
            page = clinicRepository.findAll(pageable);
        } else if (area == null || area.isBlank()) {
            page = clinicRepository.findByCityIgnoreCase(city.trim(), pageable);
        } else {
            page = clinicRepository.findByCityIgnoreCaseAndAreaIgnoreCase(city.trim(), area.trim(), pageable);
        }

        return PageResponse.from(page, ClinicResponse::from);
    }

    /** Updates name, area and city. */
    @Transactional
    public ClinicResponse updateDetails(Long id, UpdateClinicRequest request) {
        Clinic clinic = findOrThrow(id);
        clinic.updateDetails(request.name(), request.area(), request.city());
        // No save(): the entity is managed, so dirty checking issues the UPDATE at commit
        return ClinicResponse.from(clinic);
    }

    /** Replaces the clinic's booking policy (timezone, release time, booking window). */
    @Transactional
    public ClinicResponse updateBookingPolicy(Long id, UpdateBookingPolicyRequest request) {
        Clinic clinic = findOrThrow(id);

        clinic.updateBookingPolicy(
                validTimezone(request.timezone()),
                request.releaseTime(),
                request.bookingWindowDays()
        );

        return ClinicResponse.from(clinic);
    }

    /** All clinic ids, for background jobs. */
    public List<Long> findAllIds() {
        return clinicRepository.findAllIds();
    }

    public LocalDate today(Long clinicId) {
        Clinic clinic = findOrThrow(clinicId);
        return LocalDate.now(ZoneId.of(clinic.getTimezone()));
    }

    /** Clinic names by id, in one query (for lists such as "clinics you work at"). Unknown ids are left out. */
    public Map<Long, String> findNames(Collection<Long> ids) {
        return clinicRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Clinic::getId, Clinic::getName));
    }

    private Clinic findOrThrow(Long id) {
        return clinicRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Clinic", id));
    }

    /** Rejects unknown zone ids (e.g. "Asia/Kolkatta") before they reach the database. */
    private String validTimezone(String timezone) {
        try {
            return ZoneId.of(timezone).getId();
        } catch (DateTimeException e) {
            throw new BusinessException("Invalid timezone: " + timezone, e);
        }
    }


    /** Throws 404 if the clinic doesn't exist. Used by other features before working with a clinic's data. */
    public void ensureExists(Long clinicId) {
        if (!clinicRepository.existsById(clinicId)) {
            throw new NotFoundException("Clinic", clinicId);
        }
    }

}

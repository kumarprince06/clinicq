package com.clinicq.appointment.doctor;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LeaveApiTest extends BaseIntegrationTest {

    private static final String ZONE = "Asia/Kolkata";

    private long clinicId;
    private long doctorId;
    private LocalDate today;   // today in the CLINIC's timezone, the same rule the service uses

    @BeforeEach
    void createDoctor() throws Exception {
        clinicId = createClinic("Sharma Clinic", ZONE);
        doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
        actAsAdminOf(clinicId);
        today = LocalDate.now(ZoneId.of(ZONE));
    }

    // ---------- helpers ----------

    private String leaves(long clinic, long doctor) {
        return API + "/clinics/" + clinic + "/doctors/" + doctor + "/leaves";
    }

    private ResultActions addLeave(long clinic, long doctor, LocalDate from, LocalDate to, String reason)
            throws Exception {
        String reasonJson = reason == null ? "" : ",\"reason\":\"" + reason + "\"";
        return mockMvc.perform(post(leaves(clinic, doctor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromDate\":\"%s\",\"toDate\":\"%s\"%s}".formatted(from, to, reasonJson)));
    }

    private long addLeaveAndReturnId(LocalDate from, LocalDate to) throws Exception {
        return postAndReturnId(leaves(clinicId, doctorId),
                "{\"fromDate\":\"%s\",\"toDate\":\"%s\"}".formatted(from, to),
                adminToken(clinicId));
    }

    /** The API refuses past leaves, so ended ones go straight into the DB (they exist in real life as history). */
    private long insertEndedLeave(LocalDate from, LocalDate to) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO leaves (clinic_id, doctor_id, from_date, to_date) VALUES (?, ?, ?, ?) RETURNING id",
                Long.class, clinicId, doctorId, from, to);
    }

    // ======================================== add ========================================

    @Test
    void addLeave_inFuture_returns201() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(10), today.plusDays(12), "Family function")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.doctorId", is((int) doctorId)))
                .andExpect(jsonPath("$.data.fromDate", is(today.plusDays(10).toString())))
                .andExpect(jsonPath("$.data.toDate", is(today.plusDays(12).toString())))
                .andExpect(jsonPath("$.data.reason", is("Family function")));
    }

    @Test
    void addLeave_endingToday_isAllowed() throws Exception {
        addLeave(clinicId, doctorId, today, today, null)
                .andExpect(status().isCreated());
    }

    @Test
    void addLeave_alreadyOngoing_isAllowed() throws Exception {
        // Started yesterday, ends tomorrow: only the END date must not be in the past
        addLeave(clinicId, doctorId, today.minusDays(1), today.plusDays(1), "Fever")
                .andExpect(status().isCreated());
    }

    @Test
    void addLeave_withBlankReason_storesNull() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(1), today.plusDays(1), "   ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.reason", nullValue()));
    }

    @Test
    void addLeave_withoutReason_storesNull() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(1), today.plusDays(1), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.reason", nullValue()));
    }

    @Test
    void addLeave_trimsReason() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(1), today.plusDays(1), "  Conference  ")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.reason", is("Conference")));
    }

    // ================================ business rules → 422 ================================

    @Test
    void addLeave_endingInPast_returns422() throws Exception {
        addLeave(clinicId, doctorId, today.minusDays(3), today.minusDays(1), null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("Leave cannot end in the past (today is " + today + ")")));
    }

    @Test
    void addLeave_usesTheClinicsTimezoneForToday() throws Exception {
        // Kiritimati (UTC+14) and Pago Pago (UTC-11) are 25 hours apart, so Kiritimati's date is
        // ALWAYS at least one day ahead. A leave ending on Pago Pago's "today" is fine there,
        // but already in the past for the Kiritimati clinic. Deterministic at any time of day.
        long aheadClinic = createClinic("Ahead Clinic", "Pacific/Kiritimati");
        long behindClinic = createClinic("Behind Clinic", "Pacific/Pago_Pago");
        long aheadDoctor = createDoctor(aheadClinic, "Ahead", "CARDIOLOGY");
        long behindDoctor = createDoctor(behindClinic, "Behind", "CARDIOLOGY");

        LocalDate behindToday = LocalDate.now(ZoneId.of("Pacific/Pago_Pago"));
        actAsAdminOf(behindClinic);

        addLeave(behindClinic, behindDoctor, behindToday, behindToday, null)
                .andExpect(status().isCreated());

        actAsAdminOf(aheadClinic);
        addLeave(aheadClinic, aheadDoctor, behindToday, behindToday, null)
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void addLeave_withFromAfterTo_returns422() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(5), today.plusDays(4), null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("fromDate must not be after toDate")));
    }

    @Test
    void addLeave_overlappingExisting_returns422() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(10), today.plusDays(12), null)
                .andExpect(status().isCreated());

        // Shares day +12 with the first leave (dates are inclusive)
        addLeave(clinicId, doctorId, today.plusDays(12), today.plusDays(15), null)
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void addLeave_insideExisting_returns422() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(10), today.plusDays(20), null)
                .andExpect(status().isCreated());

        addLeave(clinicId, doctorId, today.plusDays(12), today.plusDays(13), null)
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void addLeave_touchingExisting_isAllowed() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(10), today.plusDays(12), null)
                .andExpect(status().isCreated());

        // Starts the day after the first leave ends: no shared day
        addLeave(clinicId, doctorId, today.plusDays(13), today.plusDays(14), null)
                .andExpect(status().isCreated());
    }

    @Test
    void addLeave_overlappingAnotherDoctorsLeave_isAllowed() throws Exception {
        long secondDoctor = createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        addLeave(clinicId, doctorId, today.plusDays(10), today.plusDays(12), null)
                .andExpect(status().isCreated());

        // The overlap rule is per doctor
        addLeave(clinicId, secondDoctor, today.plusDays(10), today.plusDays(12), null)
                .andExpect(status().isCreated());
    }

    // ================================== validation → 400 ==================================

    @Test
    void addLeave_withoutDates_returns400ForBoth() throws Exception {
        mockMvc.perform(post(leaves(clinicId, doctorId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(2)));
    }

    @Test
    void addLeave_withInvalidDate_returns400() throws Exception {
        mockMvc.perform(post(leaves(clinicId, doctorId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromDate\":\"2026-13-01\",\"toDate\":\"2026-12-29\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed request body")));
    }

    @Test
    void addLeave_withReasonTooLong_returns400() throws Exception {
        addLeave(clinicId, doctorId, today.plusDays(1), today.plusDays(1), "a".repeat(201))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("reason")));
    }

    // ======================================= list ========================================

    @Test
    void listLeaves_isEmptyAtFirst() throws Exception {
        mockMvc.perform(get(leaves(clinicId, doctorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.doctorId", is((int) doctorId)))
                .andExpect(jsonPath("$.data.leaves", hasSize(0)));
    }

    @Test
    void listLeaves_showsFutureAndOngoing_sortedByFromDate_hidesEnded() throws Exception {
        insertEndedLeave(today.minusDays(10), today.minusDays(8));                // ended: hidden
        addLeave(clinicId, doctorId, today.plusDays(20), today.plusDays(21), null);   // future
        addLeave(clinicId, doctorId, today.minusDays(1), today.plusDays(1), null);    // ongoing

        mockMvc.perform(get(leaves(clinicId, doctorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leaves", hasSize(2)))
                .andExpect(jsonPath("$.data.leaves[0].fromDate", is(today.minusDays(1).toString())))
                .andExpect(jsonPath("$.data.leaves[1].fromDate", is(today.plusDays(20).toString())));
    }

    @Test
    void listLeaves_onlyShowsThisDoctor() throws Exception {
        long secondDoctor = createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        addLeave(clinicId, secondDoctor, today.plusDays(5), today.plusDays(5), null);

        mockMvc.perform(get(leaves(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.leaves", hasSize(0)));
    }

    // ====================================== cancel =======================================

    @Test
    void cancelLeave_returns204AndRemovesIt() throws Exception {
        long leaveId = addLeaveAndReturnId(today.plusDays(10), today.plusDays(12));

        mockMvc.perform(delete(leaves(clinicId, doctorId) + "/" + leaveId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        mockMvc.perform(get(leaves(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.leaves", hasSize(0)));
    }

    @Test
    void cancelLeave_twice_returns404TheSecondTime() throws Exception {
        long leaveId = addLeaveAndReturnId(today.plusDays(10), today.plusDays(12));

        mockMvc.perform(delete(leaves(clinicId, doctorId) + "/" + leaveId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete(leaves(clinicId, doctorId) + "/" + leaveId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Leave " + leaveId + " not found")));
    }

    @Test
    void cancelLeave_ongoing_isAllowed() throws Exception {
        long leaveId = addLeaveAndReturnId(today.minusDays(1), today.plusDays(1));

        mockMvc.perform(delete(leaves(clinicId, doctorId) + "/" + leaveId))
                .andExpect(status().isNoContent());
    }

    @Test
    void cancelLeave_alreadyEnded_returns422AndKeepsIt() throws Exception {
        long leaveId = insertEndedLeave(today.minusDays(10), today.minusDays(8));

        mockMvc.perform(delete(leaves(clinicId, doctorId) + "/" + leaveId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message",
                        is("Leave already ended on " + today.minusDays(8) + " and cannot be cancelled")));

        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM leaves WHERE id = ?", Integer.class, leaveId);
        org.junit.jupiter.api.Assertions.assertEquals(1, count);
    }

    // =================================== tenant and 404 ===================================

    @Test
    void leaves_ofAnotherClinicsDoctor_return404() throws Exception {
        long otherClinic = createClinic("City Care", ZONE);
        long otherDoctor = createDoctor(otherClinic, "Khan", "DERMATOLOGY");

        mockMvc.perform(get(leaves(clinicId, otherDoctor)))
                .andExpect(status().isNotFound());
        addLeave(clinicId, otherDoctor, today.plusDays(1), today.plusDays(1), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelLeave_throughAnotherDoctorsUrl_returns404AndKeepsIt() throws Exception {
        long secondDoctor = createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        long leaveId = addLeaveAndReturnId(today.plusDays(10), today.plusDays(12));   // Rao's leave

        mockMvc.perform(delete(leaves(clinicId, secondDoctor) + "/" + leaveId))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(leaves(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.leaves", hasSize(1)));
    }

    @Test
    void leaves_ofMissingDoctor_return404() throws Exception {
        mockMvc.perform(get(leaves(clinicId, 999)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Doctor 999 not found")));
    }
}
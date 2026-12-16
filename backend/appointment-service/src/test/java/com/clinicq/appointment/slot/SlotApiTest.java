package com.clinicq.appointment.slot;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.slot.service.SlotGenerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.stream.Collectors;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SlotApiTest extends BaseIntegrationTest {

    private static final String ZONE = "Asia/Kolkata";

    @Autowired
    private SlotGenerationService slotGenerationService;

    private long clinicId;
    private long doctorId;
    private LocalDate today;

    @BeforeEach
    void setUp() throws Exception {
        clinicId = createClinic("Sharma Clinic", ZONE);          // release 08:00, window 7 days
        doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
        actAsAdminOf(clinicId);                       // before any protected request
        today = LocalDate.now(ZoneId.of(ZONE));
        putEveryDay(clinicId, doctorId);                          // 09:00-10:00, 20 min → 3 slots a day
        slotGenerationService.generateForClinic(clinicId);        // today .. today + 7
    }

    // ---------- helpers ----------

    private void putEveryDay(long clinic, long doctor) throws Exception {
        String blocks = Arrays.stream(DayOfWeek.values())
                .map(day -> "{\"dayOfWeek\":\"%s\",\"startTime\":\"09:00\",\"endTime\":\"10:00\",\"slotMinutes\":20}"
                        .formatted(day))
                .collect(Collectors.joining(","));
        mockMvc.perform(put(API + "/clinics/" + clinic + "/doctors/" + doctor + "/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocks\":[" + blocks + "]}"))
                .andExpect(status().isOk());
    }

    private ResultActions getSlots(long clinic, long doctor, LocalDate date) throws Exception {
        return mockMvc.perform(get(API + "/clinics/" + clinic + "/doctors/" + doctor + "/slots")
                .param("date", date.toString()));
    }

    /** "2026-12-15T09:00:00+05:30": how the API shows clinic-local times */
    private String local(LocalDate date, String time) {
        return ZonedDateTime.of(date, LocalTime.parse(time), ZoneId.of(ZONE))
                .toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    // ---------- released date ----------

    @Test
    void releasedDate_returnsItsSlotsInClinicLocalTime() throws Exception {
        LocalDate date = today.plusDays(1);

        getSlots(clinicId, doctorId, date)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.doctorId", is((int) doctorId)))
                .andExpect(jsonPath("$.data.date", is(date.toString())))
                .andExpect(jsonPath("$.data.timezone", is(ZONE)))
                .andExpect(jsonPath("$.data.released", is(true)))
                .andExpect(jsonPath("$.data.slots", hasSize(3)))
                .andExpect(jsonPath("$.data.slots[0].startsAt", is(local(date, "09:00"))))
                .andExpect(jsonPath("$.data.slots[0].endsAt", is(local(date, "09:20"))))
                .andExpect(jsonPath("$.data.slots[2].startsAt", is(local(date, "09:40"))));
    }

    @Test
    void bookedSlotsAreHidden() throws Exception {
        LocalDate date = today.plusDays(1);
        // Phase B will do this through holds and bookings; here, straight in the DB
        jdbcTemplate.update("""
                UPDATE slots SET status = 'BOOKED'
                WHERE doctor_id = ? AND starts_at = ?
                """, doctorId, ZonedDateTime.of(date, LocalTime.of(9, 20), ZoneId.of(ZONE)).toOffsetDateTime());

        getSlots(clinicId, doctorId, date)
                .andExpect(jsonPath("$.data.slots", hasSize(2)))
                .andExpect(jsonPath("$.data.slots[0].startsAt", is(local(date, "09:00"))))
                .andExpect(jsonPath("$.data.slots[1].startsAt", is(local(date, "09:40"))));
    }

    @Test
    void pastSlotsAreHidden() throws Exception {
        // Generation starts at today, so create yesterday's slot directly: released long ago, already started
        LocalDate yesterday = today.minusDays(1);
        jdbcTemplate.update("""
                INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, released_at)
                VALUES (?, ?, ?, ?, ?)
                """, clinicId, doctorId,
                ZonedDateTime.of(yesterday, LocalTime.of(9, 0), ZoneId.of(ZONE)).toOffsetDateTime(),
                ZonedDateTime.of(yesterday, LocalTime.of(9, 20), ZoneId.of(ZONE)).toOffsetDateTime(),
                ZonedDateTime.of(yesterday.minusDays(7), LocalTime.of(8, 0), ZoneId.of(ZONE)).toOffsetDateTime());

        getSlots(clinicId, doctorId, yesterday)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.released", is(true)))
                .andExpect(jsonPath("$.data.slots", hasSize(0)));
    }

    @Test
    void onlyThisDoctorsSlotsAreReturned() throws Exception {
        long otherDoctorId = createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        putEveryDay(clinicId, otherDoctorId);
        slotGenerationService.generateForClinic(clinicId);

        getSlots(clinicId, doctorId, today.plusDays(1))
                .andExpect(jsonPath("$.data.slots", hasSize(3)));
    }

    // ---------- not released yet ----------

    @Test
    void notYetReleasedDate_returnsNoSlotsAndWhenItOpens() throws Exception {
        // today + 8 opens tomorrow at 08:00 (window 7): always in the future, whatever the time now
        LocalDate date = today.plusDays(8);

        getSlots(clinicId, doctorId, date)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.released", is(false)))
                .andExpect(jsonPath("$.data.releasedAt", is(local(today.plusDays(1), "08:00"))))
                .andExpect(jsonPath("$.data.slots", hasSize(0)));
    }

    // ---------- doctor state, tenant, validation ----------

    @Test
    void inactiveDoctor_hasNoBookableSlots() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/deactivate"))
                .andExpect(status().isOk());

        getSlots(clinicId, doctorId, today.plusDays(1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slots", hasSize(0)));
    }

    @Test
    void anotherClinicsDoctor_returns404() throws Exception {
        long otherClinicId = createClinic("City Care", ZONE);
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");

        getSlots(clinicId, otherDoctorId, today.plusDays(1))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Doctor " + otherDoctorId + " not found")));
    }

    @Test
    void missingDate_returns400() throws Exception {
        mockMvc.perform(get(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/slots"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void badDateFormat_returns400() throws Exception {
        mockMvc.perform(get(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/slots")
                        .param("date", "21-12-2026"))
                .andExpect(status().isBadRequest());
    }

}
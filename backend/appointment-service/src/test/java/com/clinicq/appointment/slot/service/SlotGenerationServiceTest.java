package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SlotGenerationServiceTest extends BaseIntegrationTest {

    private static final String ZONE = "Asia/Kolkata";
    private static final int WINDOW_DAYS = 7;                 // clinic default
    private static final int DAYS_GENERATED = WINDOW_DAYS + 1; // today .. today + 7, inclusive
    private static final int SLOTS_PER_DAY = 3;               // 09:00-10:00 in 20-minute slots

    @Autowired
    private SlotGenerationService slotGenerationService;

    private long clinicId;
    private long doctorId;
    private LocalDate today;

    @BeforeEach
    void setUp() throws Exception {
        clinicId = createClinic("Sharma Clinic", ZONE);
        doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
        actAsAdminOf(clinicId);                       // before any protected request
        today = LocalDate.now(ZoneId.of(ZONE));
        putEveryDay(clinicId, doctorId, "09:00", "10:00", 20);
    }

    // ---------- helpers ----------

    /** Same block on all seven weekdays, so every generated date has slots */
    private void putEveryDay(long clinic, long doctor, String start, String end, int slotMinutes) throws Exception {
        String blocks = Arrays.stream(java.time.DayOfWeek.values())
                .map(day -> """
                        {"dayOfWeek":"%s","startTime":"%s","endTime":"%s","slotMinutes":%d}
                        """.formatted(day, start, end, slotMinutes).strip())
                .collect(Collectors.joining(","));
        mockMvc.perform(put(API + "/clinics/" + clinic + "/doctors/" + doctor + "/schedule")
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken(clinic)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocks\":[" + blocks + "]}"))
                .andExpect(status().isOk());
    }

    private int countSlots(long doctor) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM slots WHERE doctor_id = ?", Integer.class, doctor);
    }

    // ---------- tests ----------

    @Test
    void generatesSlotsForTodayThroughTheBookingWindow() {
        int inserted = slotGenerationService.generateForClinic(clinicId);

        assertThat(inserted).isEqualTo(DAYS_GENERATED * SLOTS_PER_DAY);   // 8 days × 3 = 24
        assertThat(countSlots(doctorId)).isEqualTo(24);
    }

    @Test
    void runningTwice_insertsNothingTheSecondTime() {
        slotGenerationService.generateForClinic(clinicId);

        int secondRun = slotGenerationService.generateForClinic(clinicId);

        // ON CONFLICT (doctor_id, starts_at) DO NOTHING: no error, no duplicates
        assertThat(secondRun).isZero();
        assertThat(countSlots(doctorId)).isEqualTo(24);
    }

    @Test
    void addingScheduleHoursLater_addsOnlyTheNewSlots() throws Exception {
        slotGenerationService.generateForClinic(clinicId);

        // Extend every day to 11:00: three more slots per day (10:00, 10:20, 10:40)
        putEveryDay(clinicId, doctorId, "09:00", "11:00", 20);
        int secondRun = slotGenerationService.generateForClinic(clinicId);

        assertThat(secondRun).isEqualTo(DAYS_GENERATED * 3);
        assertThat(countSlots(doctorId)).isEqualTo(48);
    }

    @Test
    void skipsLeaveDays() throws Exception {
        LocalDate leaveDay = today.plusDays(3);
        postAndReturnId(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/leaves",
                "{\"fromDate\":\"%s\",\"toDate\":\"%s\"}".formatted(leaveDay, leaveDay),
                adminToken(clinicId));

        slotGenerationService.generateForClinic(clinicId);

        assertThat(countSlots(doctorId)).isEqualTo((DAYS_GENERATED - 1) * SLOTS_PER_DAY);   // 21
    }

    @Test
    void skipsInactiveDoctors() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/deactivate"))
                .andExpect(status().isOk());

        int inserted = slotGenerationService.generateForClinic(clinicId);

        assertThat(inserted).isZero();
        assertThat(countSlots(doctorId)).isZero();
    }

    @Test
    void onlyGeneratesForTheGivenClinic() throws Exception {
        long otherClinicId = createClinic("City Care", ZONE);
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");
        putEveryDay(otherClinicId, otherDoctorId, "09:00", "10:00", 20);

        slotGenerationService.generateForClinic(clinicId);

        assertThat(countSlots(doctorId)).isEqualTo(24);
        assertThat(countSlots(otherDoctorId)).isZero();
    }

    @Test
    void savedSlotsBelongToTheDoctorsClinicAndAreAvailable() {
        slotGenerationService.generateForClinic(clinicId);

        Integer wrong = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM slots WHERE doctor_id = ? AND (clinic_id <> ? OR status <> 'AVAILABLE')",
                Integer.class, doctorId, clinicId);
        assertThat(wrong).isZero();
    }
}
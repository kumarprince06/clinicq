package com.clinicq.appointment.doctor;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ScheduleApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long doctorId;

    @BeforeEach
    void createDoctor() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
        actAsAdminOf(clinicId);
    }

    private String schedule(long clinic, long doctor) {
        return API + "/clinics/" + clinic + "/doctors/" + doctor + "/schedule";
    }

    // ---------- JSON helpers ----------

    private static String block(String day, String start, String end, int slotMinutes) {
        return """
                {"dayOfWeek":"%s","startTime":"%s","endTime":"%s","slotMinutes":%d}
                """.formatted(day, start, end, slotMinutes).strip();
    }

    private static String week(String... blocks) {
        return "{\"blocks\":[" + String.join(",", blocks) + "]}";
    }

    private ResultActions putWeek(long clinic, long doctor, String body) throws Exception {
        return mockMvc.perform(put(schedule(clinic, doctor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    // ===================================== happy paths =====================================

    @Test
    void getSchedule_isEmptyAtFirst() throws Exception {
        mockMvc.perform(get(schedule(clinicId, doctorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.doctorId", is((int) doctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(0)));
    }

    @Test
    void putSchedule_returnsBlocksSortedByDayThenTime() throws Exception {
        // Sent unsorted on purpose; Monday blocks touch at 13:00, which is allowed
        putWeek(clinicId, doctorId, week(
                block("WEDNESDAY", "10:00", "12:00", 15),
                block("MONDAY", "13:00", "17:00", 20),
                block("MONDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Schedule updated")))
                .andExpect(jsonPath("$.data.blocks", hasSize(3)))
                .andExpect(jsonPath("$.data.blocks[0].dayOfWeek", is("MONDAY")))
                .andExpect(jsonPath("$.data.blocks[0].startTime", is("09:00")))
                .andExpect(jsonPath("$.data.blocks[1].dayOfWeek", is("MONDAY")))
                .andExpect(jsonPath("$.data.blocks[1].startTime", is("13:00")))
                .andExpect(jsonPath("$.data.blocks[2].dayOfWeek", is("WEDNESDAY")));
    }

    @Test
    void getSchedule_returnsWhatWasSaved() throws Exception {
        putWeek(clinicId, doctorId, week(block("FRIDAY", "09:00", "12:00", 30)))
                .andExpect(status().isOk());

        mockMvc.perform(get(schedule(clinicId, doctorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocks", hasSize(1)))
                .andExpect(jsonPath("$.data.blocks[0].dayOfWeek", is("FRIDAY")))
                .andExpect(jsonPath("$.data.blocks[0].endTime", is("12:00")))
                .andExpect(jsonPath("$.data.blocks[0].slotMinutes", is(30)));
    }

    @Test
    void putSchedule_replacesTheWholeWeek() throws Exception {
        putWeek(clinicId, doctorId, week(
                block("MONDAY", "09:00", "13:00", 20),
                block("TUESDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk());

        putWeek(clinicId, doctorId, week(block("FRIDAY", "09:00", "12:00", 30)))
                .andExpect(status().isOk());

        mockMvc.perform(get(schedule(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(1)))
                .andExpect(jsonPath("$.data.blocks[0].dayOfWeek", is("FRIDAY")));
    }

    @Test
    void putSchedule_withSameBlocksAgain_succeeds() throws Exception {
        // uq_schedules_block = UNIQUE (doctor_id, day_of_week, start_time).
        // If the old rows were deleted at flush time (inserts run before deletes),
        // re-saving an unchanged Monday 09:00 block would violate it.
        // The JPQL bulk delete runs immediately, so this must pass.
        String sameWeek = week(block("MONDAY", "09:00", "13:00", 20));

        putWeek(clinicId, doctorId, sameWeek).andExpect(status().isOk());
        putWeek(clinicId, doctorId, sameWeek)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocks", hasSize(1)));
    }

    @Test
    void putSchedule_withEmptyList_clearsTheWeek() throws Exception {
        putWeek(clinicId, doctorId, week(block("MONDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk());

        putWeek(clinicId, doctorId, week())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocks", hasSize(0)));

        mockMvc.perform(get(schedule(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(0)));
    }

    @Test
    void putSchedule_forInactiveDoctor_isAllowed() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/doctors/" + doctorId + "/deactivate"))
                .andExpect(status().isOk());

        putWeek(clinicId, doctorId, week(block("MONDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk());
    }

    // ================================ business rules → 422 ================================

    @Test
    void putSchedule_withOverlappingBlocks_returns422AndKeepsOldWeek() throws Exception {
        putWeek(clinicId, doctorId, week(block("FRIDAY", "09:00", "12:00", 30)))
                .andExpect(status().isOk());

        putWeek(clinicId, doctorId, week(
                block("MONDAY", "09:00", "13:00", 20),
                block("MONDAY", "12:00", "14:00", 20)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("MONDAY 09:00-13:00 overlaps 12:00-14:00")));

        // Validation runs before the delete, so the old week is untouched
        mockMvc.perform(get(schedule(clinicId, doctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(1)))
                .andExpect(jsonPath("$.data.blocks[0].dayOfWeek", is("FRIDAY")));
    }

    @Test
    void putSchedule_sameTimesOnDifferentDays_isAllowed() throws Exception {
        putWeek(clinicId, doctorId, week(
                block("MONDAY", "09:00", "13:00", 20),
                block("TUESDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.blocks", hasSize(2)));
    }

    @Test
    void putSchedule_withLengthNotMultipleOfSlot_returns422() throws Exception {
        putWeek(clinicId, doctorId, week(block("MONDAY", "09:00", "12:50", 20)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("MONDAY 09:00-12:50 is not a multiple of 20 minutes")));
    }

    @Test
    void putSchedule_withStartAfterEnd_returns422() throws Exception {
        putWeek(clinicId, doctorId, week(block("MONDAY", "13:00", "09:00", 20)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("startTime must be before endTime")));
    }

    // ================================== validation → 400 ==================================

    @Test
    void putSchedule_withoutBlocks_returns400() throws Exception {
        putWeek(clinicId, doctorId, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("blocks")));
    }

    @Test
    void putSchedule_withInvalidNestedField_returns400WithPath() throws Exception {
        // Proves @Valid on the list validates each block, not just the list
        putWeek(clinicId, doctorId, week(block("MONDAY", "09:00", "10:00", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("blocks[0].slotMinutes")));
    }

    @Test
    void putSchedule_withUnknownDay_returns400() throws Exception {
        putWeek(clinicId, doctorId, week(block("MON", "09:00", "10:00", 20)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed request body")));
    }

    @Test
    void putSchedule_withTooManyBlocks_returns400() throws Exception {
        // 51 non-overlapping 10-minute Monday blocks; the list limit is 50
        String blocks = IntStream.range(0, 51)
                .mapToObj(i -> block("MONDAY",
                        "%02d:%02d".formatted(6 + i / 6, (i % 6) * 10),
                        "%02d:%02d".formatted(6 + (i + 1) / 6, ((i + 1) % 6) * 10),
                        10))
                .collect(Collectors.joining(","));

        putWeek(clinicId, doctorId, "{\"blocks\":[" + blocks + "]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("blocks")));
    }

    // =================================== tenant and 404 ===================================

    @Test
    void schedule_ofAnotherClinicsDoctor_returns404AndIsUntouched() throws Exception {
        long otherClinicId = createClinic("City Care", "Asia/Kolkata");
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");
        actAsAdminOf(otherClinicId);

        putWeek(otherClinicId, otherDoctorId, week(block("FRIDAY", "09:00", "12:00", 30)))
                .andExpect(status().isOk());
        actAsAdminOf(clinicId);
        mockMvc.perform(get(schedule(clinicId, otherDoctorId)))
                .andExpect(status().isNotFound());
        putWeek(clinicId, otherDoctorId, week())
                .andExpect(status().isNotFound());

        // The empty-list PUT through the wrong clinic must NOT have cleared it
        actAsAdminOf(otherClinicId);
        mockMvc.perform(get(schedule(otherClinicId, otherDoctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(1)));
    }

    @Test
    void schedule_ofMissingDoctor_returns404() throws Exception {
        mockMvc.perform(get(schedule(clinicId, 999)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Doctor 999 not found")));
    }

    @Test
    void replacingOneDoctorsWeek_doesNotTouchAnotherDoctor() throws Exception {
        long secondDoctorId = createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        putWeek(clinicId, secondDoctorId, week(block("MONDAY", "09:00", "13:00", 20)))
                .andExpect(status().isOk());

        // Clearing Rao's week runs "delete ... where doctor.id = :doctorId" for Rao only
        putWeek(clinicId, doctorId, week()).andExpect(status().isOk());

        mockMvc.perform(get(schedule(clinicId, secondDoctorId)))
                .andExpect(jsonPath("$.data.blocks", hasSize(1)));
    }
}
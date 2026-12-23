package com.clinicq.appointment.booking;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.common.idempotency.IdempotencyFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HoldApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long doctorId;
    private long slotId;

    @BeforeEach
    void createReleasedSlot() throws Exception {
        clinicId = createClinic("Hold Clinic", "Asia/Kolkata");
        doctorId = createDoctor(clinicId, "Rao", "GENERAL_PHYSICIAN");
        slotId = insertSlot(clinicId, doctorId, "1 day", "-1 hour");   // tomorrow, released an hour ago
    }

    @Test
    void patientHoldsAReleasedSlot() throws Exception {
        TestPatient asha = newPatient();

        hold(asha.token(), slotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slotId", is((int) slotId)))
                .andExpect(jsonPath("$.data.holdExpiresAt", notNullValue()));

        assertThat(slotStatus(slotId)).isEqualTo("HELD");
        assertThat(heldBy(slotId)).isEqualTo(asha.id());
    }

    @Test
    void secondPatient_gets409WhileTheHoldLasts() throws Exception {
        hold(newPatient().token(), slotId).andExpect(status().isOk());

        hold(newPatient().token(), slotId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("This slot was just taken. Please choose another.")));
    }

    @Test
    void expiredHold_canBeTakenOverAtOnce() throws Exception {
        hold(newPatient().token(), slotId).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE slots SET hold_expires_at = now() - interval '1 minute' WHERE id = ?", slotId);
        TestPatient ravi = newPatient();

        hold(ravi.token(), slotId).andExpect(status().isOk());

        assertThat(heldBy(slotId)).isEqualTo(ravi.id());
    }

    @Test
    void holdingANewSlot_releasesThePreviousOne() throws Exception {
        long secondSlot = insertSlot(clinicId, doctorId, "1 day 1 hour", "-1 hour");
        TestPatient asha = newPatient();

        hold(asha.token(), slotId).andExpect(status().isOk());
        hold(asha.token(), secondSlot).andExpect(status().isOk());

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
        assertThat(heldBy(secondSlot)).isEqualTo(asha.id());
    }

    @Test
    void sameSlotAgain_bySameHolder_keepsTheHoldWithoutExtendingIt() throws Exception {
        String token = newPatient().token();
        hold(token, slotId).andExpect(status().isOk());
        Timestamp firstExpiry = holdExpiry(slotId);

        hold(token, slotId).andExpect(status().isOk());

        assertThat(holdExpiry(slotId)).isEqualTo(firstExpiry);
    }

    @Test
    void notReleasedYet_returns409() throws Exception {
        long later = insertSlot(clinicId, doctorId, "8 days", "1 day");   // opens tomorrow

        hold(newPatient().token(), later).andExpect(status().isConflict());
        assertThat(slotStatus(later)).isEqualTo("AVAILABLE");
    }

    @Test
    void inactiveDoctor_returns409() throws Exception {
        jdbcTemplate.update("UPDATE doctors SET active = false WHERE id = ?", doctorId);

        hold(newPatient().token(), slotId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("This doctor isn't taking bookings right now.")));
    }

    @Test
    void anotherClinicsSlot_returns404() throws Exception {
        long otherClinic = createClinic("Other Clinic", "Asia/Kolkata");
        long otherSlot = insertSlot(otherClinic, createDoctor(otherClinic, "Sen", "GENERAL_PHYSICIAN"), "1 day", "-1 hour");

        hold(newPatient().token(), otherSlot).andExpect(status().isNotFound());   // through clinicId's path
    }

    @Test
    void withoutLogin_returns401() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/holds")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotId\":" + slotId + "}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingSlotId_returns400() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/holds")
                        .header(HttpHeaders.AUTHORIZATION, bearer(newPatient().token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void release_freesOnlyYourOwnHold() throws Exception {
        TestPatient asha = newPatient();
        hold(asha.token(), slotId).andExpect(status().isOk());

        release(newPatient().token(), slotId).andExpect(status().isNoContent());   // someone else: no effect
        assertThat(slotStatus(slotId)).isEqualTo("HELD");

        release(asha.token(), slotId).andExpect(status().isNoContent());
        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
    }

    @Test
    void withoutIdempotencyKey_returns400AndHoldsNothing() throws Exception {
        mockMvc.perform(post(API + "/clinics/" + clinicId + "/holds")
                        .header(HttpHeaders.AUTHORIZATION, bearer(newPatient().token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotId\":" + slotId + "}"))
                .andExpect(status().isBadRequest());

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
    }

    @Test
    void sameKey_replaysTheFirstResponse_withoutRunningAgain() throws Exception {
        TestPatient asha = newPatient();
        String first = hold(asha.token(), slotId, "retry-key-001")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        release(asha.token(), slotId);   // the slot is free again

        hold(asha.token(), slotId, "retry-key-001")
                .andExpect(status().isOk())
                .andExpect(header().string(IdempotencyFilter.REPLAYED_HEADER, "true"))
                .andExpect(content().json(first));

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");   // replayed, so not held again
    }

    @Test
    void sameKey_forADifferentRequest_returns422() throws Exception {
        long secondSlot = insertSlot(clinicId, doctorId, "1 day 1 hour", "-1 hour");
        TestPatient asha = newPatient();
        hold(asha.token(), slotId, "retry-key-002").andExpect(status().isOk());

        hold(asha.token(), secondSlot, "retry-key-002").andExpect(status().isUnprocessableContent());

        assertThat(slotStatus(secondSlot)).isEqualTo("AVAILABLE");
    }

    // ---------- helpers ----------

    private ResultActions hold(String token, long slot) throws Exception {
        return hold(token, slot, UUID.randomUUID().toString());   // a fresh key: a new request
    }

    private ResultActions hold(String token, long slot, String key) throws Exception {
        return mockMvc.perform(post(API + "/clinics/" + clinicId + "/holds")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .header(IdempotencyFilter.HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"slotId\":" + slot + "}"));
    }

    private ResultActions release(String token, long slot) throws Exception {
        return mockMvc.perform(delete(API + "/clinics/" + clinicId + "/holds/" + slot)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    /** A 15-minute slot starting `startsIn` from now, released `releasedIn` from now (negative = already). */
    private long insertSlot(long clinic, long doctor, String startsIn, String releasedIn) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, status, released_at)
                VALUES (?, ?, now() + ?::interval, now() + ?::interval + interval '15 minutes', 'AVAILABLE',
                        now() + ?::interval)
                RETURNING id
                """, Long.class, clinic, doctor, startsIn, startsIn, releasedIn);
    }

    private String slotStatus(long slot) {
        return jdbcTemplate.queryForObject("SELECT status FROM slots WHERE id = ?", String.class, slot);
    }

    private Long heldBy(long slot) {
        return jdbcTemplate.queryForObject("SELECT held_by FROM slots WHERE id = ?", Long.class, slot);
    }

    private Timestamp holdExpiry(long slot) {
        return jdbcTemplate.queryForObject("SELECT hold_expires_at FROM slots WHERE id = ?", Timestamp.class, slot);
    }
}
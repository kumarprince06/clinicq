package com.clinicq.appointment.booking;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.booking.service.BookingService;
import com.clinicq.appointment.booking.service.ExpiredHoldsJob;
import com.clinicq.appointment.common.idempotency.IdempotencyFilter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class BookingApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long doctorId;
    private long slotId;

    @Autowired
    private ExpiredHoldsJob expiredHoldsJob;

    @BeforeEach
    void createReleasedSlot() throws Exception {
        clinicId = createClinic("Booking Clinic", "Asia/Kolkata");
        doctorId = createDoctor(clinicId, "Rao", "GENERAL_PHYSICIAN");
        slotId = insertSlot(doctorId, "2 days");
    }

    @Test
    void holdThenConfirm_booksTheSlot() throws Exception {
        TestPatient asha = newPatient();
        hold(asha.token(), slotId).andExpect(status().isOk());

        confirm(asha.token(), slotId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slotId", is((int) slotId)))
                .andExpect(jsonPath("$.data.status", is("BOOKED")))
                .andExpect(jsonPath("$.data.paymentMode", is("PAY_AT_CLINIC")));

        assertThat(slotStatus(slotId)).isEqualTo("BOOKED");
        assertThat(appointmentsOf(asha.id())).isEqualTo(1);
    }

    @Test
    void confirmWithoutAHold_returns409() throws Exception {
        confirm(newPatient().token(), slotId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is(BookingService.HOLD_GONE)));
    }

    @Test
    void confirmAfterTheHoldExpired_returns409() throws Exception {
        TestPatient asha = newPatient();
        hold(asha.token(), slotId).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE slots SET hold_expires_at = now() - interval '1 second' WHERE id = ?", slotId);

        confirm(asha.token(), slotId).andExpect(status().isConflict());
        assertThat(appointmentsOf(asha.id())).isZero();
    }

    @Test
    void confirmSomeoneElsesHold_returns409() throws Exception {
        hold(newPatient().token(), slotId).andExpect(status().isOk());

        confirm(newPatient().token(), slotId).andExpect(status().isConflict());
        assertThat(slotStatus(slotId)).isEqualTo("HELD");
    }

    @Test
    void secondBookingWithSameDoctorSameDay_returns422() throws Exception {
        TestPatient asha = newPatient();
        book(asha, slotId);
        long laterThatDay = insertSlot(doctorId, "2 days 1 hour");
        hold(asha.token(), laterThatDay).andExpect(status().isOk());

        confirm(asha.token(), laterThatDay).andExpect(status().isUnprocessableContent());
        assertThat(slotStatus(laterThatDay)).isEqualTo("HELD");   // the hold stays; nothing was booked
    }

    @Test
    void fourthUpcomingBooking_returns422() throws Exception {
        TestPatient asha = newPatient();
        for (int day = 2; day <= 4; day++) {                        // 3 bookings, on 3 different days
            book(asha, day == 2 ? slotId : insertSlot(doctorId, day + " days"));
        }
        long fourth = insertSlot(doctorId, "5 days");
        hold(asha.token(), fourth).andExpect(status().isOk());

        confirm(asha.token(), fourth).andExpect(status().isUnprocessableContent());
        assertThat(appointmentsOf(asha.id())).isEqualTo(3);
    }

    @Test
    void retriedConfirmWithTheSameKey_booksOnce() throws Exception {
        TestPatient asha = newPatient();
        hold(asha.token(), slotId).andExpect(status().isOk());

        confirm(asha.token(), slotId, "confirm-key-01").andExpect(status().isCreated());
        confirm(asha.token(), slotId, "confirm-key-01").andExpect(status().isCreated());   // replayed

        assertThat(appointmentsOf(asha.id())).isEqualTo(1);
    }

    @Test
    void anotherClinicsSlot_returns404() throws Exception {
        long otherClinic = createClinic("Other Clinic", "Asia/Kolkata");
        long otherDoctor = createDoctor(otherClinic, "Sen", "GENERAL_PHYSICIAN");
        long otherSlot = jdbcTemplate.queryForObject("""
                INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, status, released_at)
                VALUES (?, ?, now() + interval '2 days', now() + interval '2 days 15 minutes', 'AVAILABLE', now())
                RETURNING id
                """, Long.class, otherClinic, otherDoctor);

        confirm(newPatient().token(), otherSlot).andExpect(status().isNotFound());
    }

    @Test
    void cancel_freesTheSlotForSomeoneElse() throws Exception {
        TestPatient asha = newPatient();
        long appointmentId = bookAndGetId(asha, slotId);

        cancel(asha.token(), appointmentId).andExpect(status().isNoContent());

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM appointments WHERE id = ?", String.class, appointmentId))
                .isEqualTo("CANCELLED");
        book(newPatient(), slotId);   // the partial unique index lets a cancelled slot be booked again
    }

    @Test
    void cancelTwice_isFine() throws Exception {
        TestPatient asha = newPatient();
        long appointmentId = bookAndGetId(asha, slotId);

        cancel(asha.token(), appointmentId).andExpect(status().isNoContent());
        cancel(asha.token(), appointmentId).andExpect(status().isNoContent());
    }

    @Test
    void cancelLessThanTwoHoursBefore_returns422() throws Exception {
        TestPatient asha = newPatient();
        long soon = insertSlot(doctorId, "90 minutes");
        long appointmentId = bookAndGetId(asha, soon);

        cancel(asha.token(), appointmentId).andExpect(status().isUnprocessableContent());
        assertThat(slotStatus(soon)).isEqualTo("BOOKED");
    }

    @Test
    void cancelSomeoneElsesAppointment_returns404() throws Exception {
        long appointmentId = bookAndGetId(newPatient(), slotId);

        cancel(newPatient().token(), appointmentId).andExpect(status().isNotFound());
    }

    @Test
    void myAppointments_listsOnlyMine_newestFirst_withNames() throws Exception {
        TestPatient asha = newPatient();
        book(asha, slotId);                                   // in 2 days
        book(asha, insertSlot(doctorId, "3 days"));           // in 3 days
        book(newPatient(), insertSlot(doctorId, "4 days"));   // someone else's

        mockMvc.perform(get(API + "/me/appointments").header(HttpHeaders.AUTHORIZATION, bearer(asha.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(2)))
                .andExpect(jsonPath("$.data.content[0].clinicName", is("Booking Clinic")))
                .andExpect(jsonPath("$.data.content[0].doctorLastName", is("Rao")));
        // [0] is the later one: newest first
    }

    @Test
    void expiredHoldsJob_freesOnlyExpiredHolds() throws Exception {
        long other = insertSlot(doctorId, "3 days");
        hold(newPatient().token(), slotId).andExpect(status().isOk());
        hold(newPatient().token(), other).andExpect(status().isOk());
        jdbcTemplate.update("UPDATE slots SET hold_expires_at = now() - interval '1 minute' WHERE id = ?", slotId);

        expiredHoldsJob.releaseExpiredHolds();

        assertThat(slotStatus(slotId)).isEqualTo("AVAILABLE");
        assertThat(slotStatus(other)).isEqualTo("HELD");
    }

    // ---------- more helpers ----------

    private long bookAndGetId(TestPatient patient, long slot) throws Exception {
        hold(patient.token(), slot).andExpect(status().isOk());
        String body = confirm(patient.token(), slot).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.data.id")).longValue();
    }

    private ResultActions cancel(String token, long appointmentId) throws Exception {
        return mockMvc.perform(delete(API + "/clinics/" + clinicId + "/appointments/" + appointmentId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)));
    }

    // ---------- helpers ----------

    private void book(TestPatient patient, long slot) throws Exception {
        hold(patient.token(), slot).andExpect(status().isOk());
        confirm(patient.token(), slot).andExpect(status().isCreated());
    }

    private ResultActions hold(String token, long slot) throws Exception {
        return post(token, "/holds", slot, UUID.randomUUID().toString());
    }

    private ResultActions confirm(String token, long slot) throws Exception {
        return confirm(token, slot, UUID.randomUUID().toString());
    }

    private ResultActions confirm(String token, long slot, String key) throws Exception {
        return post(token, "/appointments", slot, key);
    }

    private ResultActions post(String token, String path, long slot, String key) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post(API + "/clinics/" + clinicId + path)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .header(IdempotencyFilter.HEADER, key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"slotId\":" + slot + "}"));
    }

    /** A released 15-minute slot of this clinic's doctor, starting `startsIn` from now. */
    private long insertSlot(long doctor, String startsIn) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, status, released_at)
                VALUES (?, ?, now() + ?::interval, now() + ?::interval + interval '15 minutes', 'AVAILABLE',
                        now() - interval '1 hour')
                RETURNING id
                """, Long.class, clinicId, doctor, startsIn, startsIn);
    }

    private String slotStatus(long slot) {
        return jdbcTemplate.queryForObject("SELECT status FROM slots WHERE id = ?", String.class, slot);
    }

    private int appointmentsOf(long patientId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM appointments WHERE patient_id = ?",
                Integer.class, patientId);
    }
}
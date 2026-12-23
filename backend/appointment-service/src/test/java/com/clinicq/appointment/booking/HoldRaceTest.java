package com.clinicq.appointment.booking;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.booking.service.HoldService;
import com.clinicq.appointment.common.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/** ADR-003's validation: many patients try to hold one slot at the same moment; exactly one may win. */
class HoldRaceTest extends BaseIntegrationTest {

    private static final int PATIENTS = 1000;

    @Autowired
    private HoldService holdService;

    @Test
    void thousandPatientsAtOnce_exactlyOneHoldsTheSlot() throws Exception {
        long clinicId = createClinic("Race Clinic", "Asia/Kolkata");
        long doctorId = createDoctor(clinicId, "Rao", "GENERAL_PHYSICIAN");
        long slotId = jdbcTemplate.queryForObject("""
                INSERT INTO slots (clinic_id, doctor_id, starts_at, ends_at, status, released_at)
                VALUES (?, ?, now() + interval '1 day', now() + interval '1 day 15 minutes', 'AVAILABLE',
                        now() - interval '1 minute')
                RETURNING id
                """, Long.class, clinicId, doctorId);
        // 1,000 patient accounts in one statement (registering them through the API would take minutes of BCrypt)
        List<Long> patients = jdbcTemplate.queryForList("""
                INSERT INTO users (first_name, last_name, email, phone)
                SELECT 'Race', 'Patient', 'race' || g || '@clinicq.test', '+9196' || lpad(g::text, 8, '0')
                  FROM generate_series(1, ?) AS g
                RETURNING id
                """, Long.class, PATIENTS);

        CountDownLatch gate = new CountDownLatch(1);
        AtomicInteger wins = new AtomicInteger();
        AtomicInteger taken = new AtomicInteger();
        List<Throwable> unexpected = new CopyOnWriteArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(64)) {
            for (long patientId : patients) {
                pool.submit(() -> {
                    try {
                        gate.await();                                   // everyone waits at the gate…
                        holdService.hold(clinicId, slotId, patientId);
                        wins.incrementAndGet();
                    } catch (ConflictException e) {
                        taken.incrementAndGet();
                    } catch (Throwable e) {
                        unexpected.add(e);
                    }
                    return null;
                });
            }
            gate.countDown();                                           // …and they all go at once
        }   // closing the pool waits for every task

        assertThat(unexpected).isEmpty();
        assertThat(wins.get()).isEqualTo(1);
        assertThat(taken.get()).isEqualTo(PATIENTS - 1);
        assertThat(jdbcTemplate.queryForObject("SELECT status FROM slots WHERE id = ?", String.class, slotId))
                .isEqualTo("HELD");
        assertThat(patients).contains(
                jdbcTemplate.queryForObject("SELECT held_by FROM slots WHERE id = ?", Long.class, slotId));
    }
}
package com.clinicq.appointment.slot.service;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.doctor.entity.Doctor;
import com.clinicq.appointment.doctor.entity.Leave;
import com.clinicq.appointment.doctor.entity.Schedule;
import com.clinicq.appointment.doctor.enums.Specialty;
import com.clinicq.appointment.slot.entity.Slot;
import com.clinicq.appointment.slot.enums.SlotStatus;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class SlotGeneratorTest extends BaseIntegrationTest {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);   // a Monday
    private static final LocalTime RELEASE_TIME = LocalTime.of(8, 0);
    private static final int WINDOW_DAYS = 7;
    private static final Long CLINIC_ID = 1L;
    private static final Long DOCTOR_ID = 10L;

    // Plain objects: no database, so no ids needed on the doctor itself
    private final Doctor doctor = new Doctor(CLINIC_ID, "Asha", "Rao", Specialty.CARDIOLOGY);

    // ---------- helpers ----------

    private Schedule block(DayOfWeek day, String start, String end, int slotMinutes) {
        return new Schedule(doctor, day, LocalTime.parse(start), LocalTime.parse(end), slotMinutes);
    }

    private List<Slot> generate(LocalDate date, List<Schedule> blocks, List<Leave> leaves) {
        return SlotGenerator.generateSlots(CLINIC_ID, DOCTOR_ID, date, blocks, leaves, IST, RELEASE_TIME, WINDOW_DAYS);
    }

    /**
     * "09:20 on that date in India" as an Instant, to compare with slot times
     */
    private static Instant ist(LocalDate date, String time) {
        return ZonedDateTime.of(date, LocalTime.parse(time), IST).toInstant();
    }

    // ---------- tests ----------

    @Test
    void splitsABlockIntoSlotsOfSlotMinutes() {
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "10:00", 20)), List.of());

        assertThat(slots).hasSize(3);
        assertThat(slots).extracting(Slot::getStartsAt)
                .containsExactly(ist(MONDAY, "09:00"), ist(MONDAY, "09:20"), ist(MONDAY, "09:40"));
        assertThat(slots.get(2).getEndsAt()).isEqualTo(ist(MONDAY, "10:00"));
    }

    @Test
    void usesTheClinicsTimezone() {
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "09:20", 20)), List.of());

        // 09:00 in India (UTC+05:30) is 03:30 UTC
        assertThat(slots.get(0).getStartsAt()).isEqualTo(Instant.parse("2026-12-21T03:30:00Z"));
    }

    @Test
    void releasesSlotsWindowDaysEarlierAtReleaseTime() {
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "10:00", 20)), List.of());

        // 21 Dec slots open on 14 Dec at 08:00 IST (7-day window)
        Instant expected = ist(LocalDate.of(2026, 12, 14), "08:00");
        assertThat(slots).allSatisfy(slot -> assertThat(slot.getReleasedAt()).isEqualTo(expected));
    }

    @Test
    void newSlotsAreAvailableAndKeepTheirIds() {
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "09:20", 20)), List.of());

        Slot slot = slots.get(0);
        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
        assertThat(slot.getClinicId()).isEqualTo(CLINIC_ID);
        assertThat(slot.getDoctorId()).isEqualTo(DOCTOR_ID);
    }

    @Test
    void ignoresBlocksOfOtherWeekdays() {
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.TUESDAY, "09:00", "10:00", 20)), List.of());

        assertThat(slots).isEmpty();
    }

    @Test
    void combinesBlocksAndSortsByTime() {
        // Afternoon block given first on purpose
        List<Slot> slots = generate(MONDAY, List.of(
                block(DayOfWeek.MONDAY, "14:00", "15:00", 30),
                block(DayOfWeek.MONDAY, "09:00", "10:00", 20)), List.of());

        assertThat(slots).extracting(Slot::getStartsAt).containsExactly(
                ist(MONDAY, "09:00"), ist(MONDAY, "09:20"), ist(MONDAY, "09:40"),
                ist(MONDAY, "14:00"), ist(MONDAY, "14:30"));
    }

    @Test
    void returnsNoSlotsOnALeaveDay() {
        Leave leave = new Leave(doctor, MONDAY.minusDays(1), MONDAY.plusDays(1), "Conference");

        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "10:00", 20)), List.of(leave));

        assertThat(slots).isEmpty();
    }

    @Test
    void leaveOnAnotherDayDoesNotMatter() {
        Leave leave = new Leave(doctor, MONDAY.plusDays(1), MONDAY.plusDays(2), null);

        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "09:00", "10:00", 20)), List.of(leave));

        assertThat(slots).hasSize(3);
    }

    @Test
    void blockNearMidnightFinishesWithoutWrapping() {
        // 22:00-23:59 with 30-minute slots: 22:00, 22:30, 23:00 fit; 23:30-00:00 would cross midnight.
        // A naive "while (start + 30 <= end)" loop would wrap past midnight and never stop.
        List<Slot> slots = generate(MONDAY, List.of(block(DayOfWeek.MONDAY, "22:00", "23:59", 30)), List.of());

        assertThat(slots).extracting(Slot::getStartsAt)
                .containsExactly(ist(MONDAY, "22:00"), ist(MONDAY, "22:30"), ist(MONDAY, "23:00"));
    }

    @Test
    void noBlocksMeansNoSlots() {
        assertThat(generate(MONDAY, List.of(), List.of())).isEmpty();
    }


}

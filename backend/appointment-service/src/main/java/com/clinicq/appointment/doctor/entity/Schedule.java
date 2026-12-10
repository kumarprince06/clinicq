package com.clinicq.appointment.doctor.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

@Getter
@Entity
@Table(name = "schedules")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Schedule extends BaseEntity {

    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "slot_minutes", nullable = false)
    private int slotMinutes;

    public Schedule(Doctor doctor, java.time.DayOfWeek dayOfWeek, LocalTime startTime,
                    LocalTime endTime, int slotMinutes) {
        this.doctor = Objects.requireNonNull(doctor, "doctor is required");
        this.clinicId = doctor.getClinicId();
        this.dayOfWeek = Objects.requireNonNull(dayOfWeek, "dayOfWeek is required");
        changeTimings(startTime, endTime, slotMinutes);
    }

    public void changeTimings(LocalTime startTime, LocalTime endTime, int slotMinutes) {
        Objects.requireNonNull(startTime, "startTime is required");
        Objects.requireNonNull(endTime, "endTime is required");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        if (slotMinutes < 5 || slotMinutes > 120) {
            throw new IllegalArgumentException("slotMinutes must be between 5 and 120");
        }
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotMinutes = slotMinutes;
    }

}

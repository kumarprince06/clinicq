package com.clinicq.appointment.doctor.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Objects;

@Getter
@Entity
@Table(name = "leaves")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Leave extends BaseEntity {

    @Column(name = "clinic_id", nullable = false)
    private Long clinicId;

    @ManyToOne(fetch = FetchType.LAZY,  optional = false)
    @JoinColumn(name = "doctor_id")
    private Doctor doctor;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "reason", length = 200)
    private String reason;

    public Leave(Doctor doctor, LocalDate fromDate, LocalDate toDate, String reason) {
        this.doctor = Objects.requireNonNull(doctor, "doctor is required");
        this.clinicId = doctor.getClinicId();
        changeDates(fromDate, toDate);
        this.reason = (reason == null || reason.isBlank()) ? null : reason.strip();
    }

    public void changeDates(LocalDate fromDate, LocalDate toDate) {
        Objects.requireNonNull(fromDate, "fromDate is required");
        Objects.requireNonNull(toDate, "toDate is required");
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("fromDate must not be after toDate");
        }
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    /** True if this leave includes the given date (both ends inclusive). */
    public boolean covers(LocalDate date) {
        return !date.isBefore(fromDate) && !date.isAfter(toDate);
    }
}

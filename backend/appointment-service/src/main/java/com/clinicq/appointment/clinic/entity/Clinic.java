package com.clinicq.appointment.clinic.entity;

import com.clinicq.appointment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Getter
@Entity
@Table(name = "clinics")
@NoArgsConstructor(access = AccessLevel.PROTECTED)  // For JPA Only
public class Clinic extends BaseEntity {

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "area", nullable = false, length = 120)
    private String area;

    @Column(name = "city", nullable = false, length = 80)
    private String city;

    @Column(name = "timezone",  nullable = false, length = 40)
    private String timezone = "UTC";

    @Column(name = "release_time", nullable = false)
    private LocalTime releaseTime = LocalTime.of(8, 0);

    @Column(name = "booking_window_days",  nullable = false)
    private int bookingWindowDays = 7;

    public Clinic(String name, String area, String city) {
        this.name = name;
        this.area = area;
        this.city = city;
    }

    public void updateDetails(String name, String area, String city) {
        this.name = name;
        this.area = area;
        this.city = city;
    }

    public void updateBookingPolicy(String timezone, LocalTime releaseTime, int bookingWindowDays) {
        if (bookingWindowDays < 1 || bookingWindowDays > 60) {
            throw new IllegalArgumentException("bookingWindowDays must be between 1 and 60");
        }
        this.timezone = timezone;
        this.releaseTime = releaseTime;
        this.bookingWindowDays = bookingWindowDays;
    }

}

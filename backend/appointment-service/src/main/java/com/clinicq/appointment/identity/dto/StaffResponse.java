package com.clinicq.appointment.identity.dto;

import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.enums.StaffStatus;

public record StaffResponse(
        Long userId,
        String firstName,
        String lastName,
        String email,
        String phone,
        Role role,
        StaffStatus status
) {

    public static StaffResponse from(ClinicMembership clinicMembership) {
        User user = clinicMembership.getUser();
        return new StaffResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                clinicMembership.getRole(),
                user.canLogIn() ? StaffStatus.ACTIVE : StaffStatus.INVITED
        );
    }
}

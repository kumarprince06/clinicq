package com.clinicq.appointment.identity.enums;

import com.clinicq.appointment.common.security.Permission;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.clinicq.appointment.common.security.Permission.*;

/** Permissions each editable role starts with when a clinic signs up. CLINIC_ADMIN always has all. */
public final class DefaultPermissions {

    private DefaultPermissions() { }

    private static final Map<Role, Set<Permission>> DEFAULTS = Map.of(

            // Front desk: reads almost everything; writes only leaves and front-desk actions
            Role.RECEPTIONIST, EnumSet.of(
                    CLINIC_SETTINGS_READ, DOCTOR_READ, SCHEDULE_READ, SLOT_READ, STAFF_READ, PERMISSION_READ,
                    LEAVE_READ, LEAVE_CREATE, LEAVE_CANCEL,
                    APPOINTMENT_READ, APPOINTMENT_CREATE, APPOINTMENT_CANCEL, PATIENT_READ,
                    QUEUE_READ, QUEUE_CHECK_IN, QUEUE_WALK_IN, QUEUE_PRIORITY, QUEUE_NO_SHOW,
                    WAITLIST_READ, NOTIFICATION_READ, FAQ_READ),

            // Doctor: sees their working day and runs their queue; changes no clinic setup
            Role.DOCTOR, EnumSet.of(
                    DOCTOR_READ, SCHEDULE_READ, LEAVE_READ, SLOT_READ, PERMISSION_READ,
                    APPOINTMENT_READ, PATIENT_READ,
                    QUEUE_READ, QUEUE_CALL_NEXT, QUEUE_NO_SHOW, QUEUE_DOCTOR_DELAY)
    );

    /** Defaults for DOCTOR and RECEPTIONIST; CLINIC_ADMIN isn't stored, it always has every permission. */
    public static Set<Permission> forRole(Role role) {
        if (role == Role.CLINIC_ADMIN) {
            throw new IllegalArgumentException("CLINIC_ADMIN always has every permission and is not stored");
        }
        return EnumSet.copyOf(DEFAULTS.get(role));
    }

}

package com.clinicq.appointment.common.security;

/** Names of the custom claims in ClinicQ's JWTs (ADR-012). Shared by token issuing and security config. */
public final class JwtClaims {

    public static final String CLINIC_ID = "clinic_id";
    public static final String ROLE = "role";
    public static final String PERMISSIONS = "permissions";

    private JwtClaims() {
    }
}
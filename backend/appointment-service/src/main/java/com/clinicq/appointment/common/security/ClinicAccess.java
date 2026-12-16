package com.clinicq.appointment.common.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * The two checks behind every clinic-scoped staff endpoint (ADR-012):
 * the token's clinic_id is the clinic in the URL, and the token carries the permission.
 */
@Component("clinicAccess")
public class ClinicAccess {

    /** Used by @RequiresPermission. */
    public boolean can(Long clinicId, String permission) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwtAuth) || clinicId == null) {
            return false;                                     // no token, or not a JWT
        }
        Object tokenClinic = jwtAuth.getToken().getClaims().get(JwtClaims.CLINIC_ID);
        if (!(tokenClinic instanceof Number number) || number.longValue() != clinicId) {
            return false;                                     // account token, or another clinic's token
        }
        return auth.getAuthorities().stream()
                .anyMatch(authority -> permission.equals(authority.getAuthority()));
    }

    /** For checks that depend on a request value, e.g. listing inactive doctors. */
    public void require(Long clinicId, Permission permission) {
        if (!can(clinicId, permission.name())) {
            throw new AccessDeniedException("You do not have permission to do this.");
        }
    }
}
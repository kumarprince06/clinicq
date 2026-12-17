package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.clinic.dto.ClinicResponse;
import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.ClinicSignupRequest;
import com.clinicq.appointment.identity.dto.ClinicSignupResponse;
import com.clinicq.appointment.identity.dto.LoginResult;
import com.clinicq.appointment.identity.dto.MembershipSummary;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.ClinicRolePermission;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.DefaultPermissions;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.repository.ClinicMembershipRepository;
import com.clinicq.appointment.identity.repository.ClinicRolePermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ClinicSignupService {

    private final ClinicService clinicService;
    private final AuthService authService;
    private final ClinicMembershipRepository  clinicMembershipRepository;
    private final ClinicRolePermissionRepository clinicRolePermissionRepository;
    private final TokenService tokenService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public LoginResult<ClinicSignupResponse> signup(ClinicSignupRequest request) {

        // 1. Admin account first: a taken email fails before any clinic row is written
        User admin = authService.createAccount(request.admin());

        // 2. The clinic (ClinicService.create joins this transaction)
        ClinicResponse clinic = clinicService.create(request.clinic());

        // 3. The admin's job at this clinic
        ClinicMembership membership = clinicMembershipRepository.save(
                new ClinicMembership(admin, clinic.id(), Role.CLINIC_ADMIN));

        // 4. Starting permissions for the editable roles (CLINIC_ADMIN has none stored: it always has all)
        List<ClinicRolePermission> defaults = Stream.of(Role.DOCTOR, Role.RECEPTIONIST)
                .flatMap(role -> DefaultPermissions.forRole(role).stream()
                        .map(permission -> new ClinicRolePermission(clinic.id(), role, permission)))
                .toList();
        clinicRolePermissionRepository.saveAll(defaults);

        // 5. Log the admin in to their new clinic
        TokenService.IssuedToken token = tokenService.clinicToken(admin, membership, EnumSet.allOf(Permission.class));
        List<MembershipSummary> memberships =
                List.of(new MembershipSummary(clinic.id(), clinic.name(), Role.CLINIC_ADMIN));

        ClinicSignupResponse response = new ClinicSignupResponse(clinic, AuthResponse.forClinic(token, membership, memberships));
        return new LoginResult<>(response, refreshTokenService.startLogin(admin, clinic.id()));
    }

}

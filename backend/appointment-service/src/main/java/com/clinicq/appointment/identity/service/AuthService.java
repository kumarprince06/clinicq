package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.ForbiddenException;
import com.clinicq.appointment.common.exception.InvalidCredentialsException;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.LoginRequest;
import com.clinicq.appointment.identity.dto.MeResponse;
import com.clinicq.appointment.identity.dto.MembershipSummary;
import com.clinicq.appointment.identity.dto.RegisterRequest;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.Role;
import com.clinicq.appointment.identity.repository.ClinicMembershipRepository;
import com.clinicq.appointment.identity.repository.ClinicRolePermissionRepository;
import com.clinicq.appointment.identity.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final int MAX_FAILED_LOGINS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final String LOCKED_MESSAGE = "Too many failed attempts. Try again in 15 minutes.";
    private final UserRepository userRepository;
    private final ClinicMembershipRepository clinicMembershipRepository;
    private final ClinicRolePermissionRepository clinicRolePermissionRepository;
    private final ClinicService clinicService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final Clock clock;
    private final String dummyHash;   // BCrypt hash of a throwaway password, for equal timing


    public AuthService(UserRepository userRepository,
                       ClinicMembershipRepository clinicMembershipRepository,
                       ClinicRolePermissionRepository clinicRolePermissionRepository,
                       ClinicService clinicService,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       Clock clock) {
        this.userRepository = userRepository;
        this.clinicMembershipRepository = clinicMembershipRepository;
        this.clinicRolePermissionRepository = clinicRolePermissionRepository;
        this.clinicService = clinicService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("timing-equaliser-not-a-real-password");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        User user = createAccount(request);
        return AuthResponse.forAccount(tokenService.accountToken(user), List.of());
    }

    /** Creates a person who can log in. Shared by self-registration and clinic signup, so the rules stay in one place. */
    @Transactional
    public User createAccount(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("An account with this email already exists.");
        }
        PasswordPolicy.checkPassword(request.password());
        String passwordHash = passwordEncoder.encode(request.password());
        return userRepository.save(User.register(request.firstName(), request.lastName(), email, request.phone(), passwordHash));
    }


    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public AuthResponse login(LoginRequest request) {
        String email = User.normalizeEmail(request.email());
        User user = userRepository.findByEmail(email).orElse(null);

        // 1. Unknown email, or invited and no password yet: same answer, same time (~100 ms of BCrypt)
        if (user == null || !user.canLogIn()) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw new InvalidCredentialsException();
        }

        // 2. Locked: refuse even the right password, and don't count this attempt
        Instant now = clock.instant();
        if (user.isLocked(now)) {
            throw new InvalidCredentialsException(LOCKED_MESSAGE);
        }

        // 3. Wrong password: count it (committed thanks to noRollbackFor), then refuse
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.recordFailedLogin(now, MAX_FAILED_LOGINS, LOCK_DURATION);
            throw new InvalidCredentialsException();
        }

        // 4. Success: clear failures, then decide which token to give
        user.recordSuccessfulLogin();

//        List<ClinicMembership> memberships = clinicMembershipRepository.findByUserId(user.getId());
//        List<MembershipSummary> summaries = toSummaries(memberships);
//
//        if (memberships.size() == 1) {
//            ClinicMembership only = memberships.get(0);
//            return AuthResponse.forClinic(tokenService.clinicToken(user, only, permissionsFor(only)), only, summaries);
//        }
//        return AuthResponse.forAccount(tokenService.accountToken(user), summaries);

        return issueTokens(user);
    }

    /**
     * The tokens for someone who just proved who they are (login or accepted invitation):
     * a clinic token if they work at exactly one clinic, otherwise an account token and their clinics.
     */
    public AuthResponse issueTokens(User user) {
        List<ClinicMembership> memberships = clinicMembershipRepository.findByUserId(user.getId());
        List<MembershipSummary> summaries = toSummaries(memberships);

        if (memberships.size() == 1) {
            ClinicMembership only = memberships.get(0);
            return AuthResponse.forClinic(tokenService.clinicToken(user, only, permissionsFor(only)), only, summaries);
        }
        return AuthResponse.forAccount(tokenService.accountToken(user), summaries);
    }

    /** Switch the session to one clinic: a new token scoped to it. Works with an account or a clinic token. */
    public AuthResponse selectClinic(Long userId, Long clinicId) {
        User user = loadActiveUser(userId);

        ClinicMembership membership = clinicMembershipRepository.findByUserIdAndClinicId(userId, clinicId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this clinic"));

        List<MembershipSummary> summaries = toSummaries(clinicMembershipRepository.findByUserId(userId));
        return AuthResponse.forClinic(
                tokenService.clinicToken(user, membership, permissionsFor(membership)), membership, summaries);
    }

    /** The person behind the token; clinicId and role come from the token itself. */
    public MeResponse me(Long userId, Long clinicIdFromToken, Role roleFromToken) {
        User user = loadActiveUser(userId);
        List<MembershipSummary> summaries = toSummaries(clinicMembershipRepository.findByUserId(userId));
        return MeResponse.from(user, clinicIdFromToken, roleFromToken, summaries);
    }

    /** The token is valid, but its account may have been removed or reset since it was issued. */
    private User loadActiveUser(Long userId) {
        return userRepository.findById(userId)
                .filter(User::canLogIn)
                .orElseThrow(InvalidCredentialsException::new);
    }

    /** Admins always hold every permission (no stored rows); other roles use this clinic's settings. */
    private Set<Permission> permissionsFor(ClinicMembership membership) {
        if (membership.isAdmin()) {
            return EnumSet.allOf(Permission.class);
        }
        return clinicRolePermissionRepository.findPermissions(membership.getClinicId(), membership.getRole());
    }

    /** One query for all clinic names (not one per membership: that would be N+1). */
    private List<MembershipSummary> toSummaries(List<ClinicMembership> memberships) {
        if (memberships.isEmpty()) {
            return List.of();
        }
        List<Long> clinicIds = memberships.stream().map(ClinicMembership::getClinicId).toList();
        Map<Long, String> names = clinicService.findNames(clinicIds);

        return memberships.stream()
                .map(m -> new MembershipSummary(m.getClinicId(), names.get(m.getClinicId()), m.getRole()))
                .sorted(Comparator.comparing(MembershipSummary::clinicName))
                .toList();
    }
}

package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.ForbiddenException;
import com.clinicq.appointment.common.exception.InvalidCredentialsException;
import com.clinicq.appointment.common.security.Permission;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.LoginRequest;
import com.clinicq.appointment.identity.dto.LoginResult;
import com.clinicq.appointment.identity.dto.MeResponse;
import com.clinicq.appointment.identity.dto.MembershipSummary;
import com.clinicq.appointment.identity.dto.RegisterRequest;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.RefreshToken;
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
    private final RefreshTokenService refreshTokenService;


    public AuthService(UserRepository userRepository,
                       ClinicMembershipRepository clinicMembershipRepository,
                       ClinicRolePermissionRepository clinicRolePermissionRepository,
                       ClinicService clinicService,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       Clock clock,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.clinicMembershipRepository = clinicMembershipRepository;
        this.clinicRolePermissionRepository = clinicRolePermissionRepository;
        this.clinicService = clinicService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("timing-equaliser-not-a-real-password");
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public LoginResult<AuthResponse> register(RegisterRequest request) {
        return issueTokens(createAccount(request));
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
    public LoginResult<AuthResponse> login(LoginRequest request) {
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
        return issueTokens(user);
    }

    /**
     * Tokens for someone who just proved who they are (login, registration, accepted invitation):
     * a clinic token if they work at exactly one clinic, otherwise an account token; plus a new login's refresh token.
     */
    public LoginResult<AuthResponse> issueTokens(User user) {
        List<ClinicMembership> memberships = clinicMembershipRepository.findByUserId(user.getId());
        Long onlyClinic = memberships.size() == 1 ? memberships.get(0).getClinicId() : null;

        AuthResponse response = accessTokenFor(user, onlyClinic, memberships);
        return new LoginResult<>(response, refreshTokenService.startLogin(user, response.clinicId()));
    }

    /** Switch to one clinic: a token scoped to it. The previous login (cookie) ends, and a new one starts. */
    @Transactional
    public LoginResult<AuthResponse> selectClinic(Long userId, Long clinicId, String currentRefreshToken) {
        User user = loadActiveUser(userId);
        List<ClinicMembership> memberships = clinicMembershipRepository.findByUserId(userId);

        if(memberships.stream().noneMatch(m -> m.getClinicId().equals(clinicId))) {
            throw new ForbiddenException("You are not a member of this clinic");
        }

        AuthResponse response = accessTokenFor(user, clinicId, memberships);
        if (currentRefreshToken != null) {
            refreshTokenService.endLogin(currentRefreshToken);
        }
        return new LoginResult<>(response, refreshTokenService.startLogin(user, clinicId));
    }

    /**
     * A new access token from the refresh cookie (ADR-013). Rebuilt from the database: if the person
     * was removed from the clinic, they get an account token instead. The refresh token rotates.
     * noRollbackFor: when reuse is detected, the family revocation must commit even though we answer 401.
     */
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public LoginResult<AuthResponse> refresh(String refreshToken) {
        RefreshToken used = refreshTokenService.use(refreshToken);
        User user = loadActiveUser(used.getUser().getId());
        List<ClinicMembership> memberships = clinicMembershipRepository.findByUserId(user.getId());

        AuthResponse response = accessTokenFor(user, used.getClinicId(), memberships);
        return new LoginResult<>(response, refreshTokenService.continueLogin(used, response.clinicId()));
    }

    /** Ends this login. Without a cookie there is nothing to end; logout still succeeds. */
    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null) {
            refreshTokenService.endLogin(refreshToken);
        }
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

    /** A clinic token if the person is (still) a member of clinicId, otherwise an account token. */
    private AuthResponse accessTokenFor(User user, Long clinicId, List<ClinicMembership> memberships) {
        List<MembershipSummary> summaries = toSummaries(memberships);
        return memberships.stream()
                .filter(m -> m.getClinicId().equals(clinicId))
                .findFirst()
                .map(m -> AuthResponse.forClinic(tokenService.clinicToken(user, m, permissionsFor(m)), m, summaries))
                .orElseGet(() -> AuthResponse.forAccount(tokenService.accountToken(user), summaries));
    }
}

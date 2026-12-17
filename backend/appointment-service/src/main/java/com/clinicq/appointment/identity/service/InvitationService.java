package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.clinic.service.ClinicService;
import com.clinicq.appointment.common.email.EmailLayout;
import com.clinicq.appointment.common.email.EmailMessage;
import com.clinicq.appointment.common.email.EmailRequestedEvent;
import com.clinicq.appointment.common.exception.BusinessException;
import com.clinicq.appointment.common.exception.NotFoundException;
import com.clinicq.appointment.common.security.SecureTokens;
import com.clinicq.appointment.identity.dto.AcceptInviteRequest;
import com.clinicq.appointment.identity.dto.AddStaffRequest;
import com.clinicq.appointment.identity.dto.AuthResponse;
import com.clinicq.appointment.identity.dto.LoginResult;
import com.clinicq.appointment.identity.dto.StaffResponse;
import com.clinicq.appointment.identity.entity.AccountToken;
import com.clinicq.appointment.identity.entity.ClinicMembership;
import com.clinicq.appointment.identity.entity.User;
import com.clinicq.appointment.identity.enums.TokenPurpose;
import com.clinicq.appointment.identity.repository.AccountTokenRepository;
import com.clinicq.appointment.identity.repository.ClinicMembershipRepository;
import com.clinicq.appointment.identity.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Adding staff by email, resending invitations, and accepting them (ADR-012). */
@Service
@Transactional(readOnly = true)
public class InvitationService {

    static final Duration INVITE_VALID_FOR = Duration.ofHours(72);
    static final String INVALID_LINK =
            "This invitation link is invalid or has expired. Ask your clinic to send a new one.";

    private final UserRepository userRepository;
    private final ClinicMembershipRepository clinicMembershipRepository;
    private final AccountTokenRepository accountTokenRepository;
    private final ClinicService clinicService;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final String baseUrl;

    public InvitationService(UserRepository userRepository,
                             ClinicMembershipRepository clinicMembershipRepository,
                             AccountTokenRepository accountTokenRepository,
                             ClinicService clinicService,
                             AuthService authService,
                             PasswordEncoder passwordEncoder,
                             ApplicationEventPublisher events,
                             Clock clock,
                             @Value("${clinicq.app.base-url}") String baseUrl) {
        this.userRepository = userRepository;
        this.clinicMembershipRepository = clinicMembershipRepository;
        this.accountTokenRepository = accountTokenRepository;
        this.clinicService = clinicService;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
        this.clock = clock;
        this.baseUrl = baseUrl;
    }


    /**
     * New email → an invited account (no password) and an invitation link.
     * Existing account with a password → just the membership and an "added" email.
     * Existing account still invited elsewhere → the membership and a fresh link (the old one stops working).
     */
    @Transactional
    public StaffResponse addStaff(Long clinicId, AddStaffRequest request) {
        String clinicName = clinicService.getById(clinicId).name();      // 404 if the clinic doesn't exist
        String email = User.normalizeEmail(request.email());

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            user = userRepository.save(
                    User.invited(request.firstName(), request.lastName(), email, request.phone()));
        } else if (clinicMembershipRepository.existsByUserIdAndClinicId(user.getId(), clinicId)) {
            throw new BusinessException("This person is already on this clinic's staff.");
        }
        // An existing person keeps their own name and phone: they own their profile, not the admin.

        ClinicMembership membership = clinicMembershipRepository.save(
                new ClinicMembership(user, clinicId, request.role()));

        if (user.canLogIn()) {
            String loginUrl = baseUrl + "/login";
            requestEmail(user,
                    "You've been added to " + clinicName + " on ClinicQ",
                    """
                    Hi %s,
            
                    %s has added you to their team on ClinicQ.
                    Log in with your existing account and pick %s to start: %s
                    """.formatted(user.getFirstName(), clinicName, clinicName, loginUrl),
                    EmailLayout.withButton(
                            "You've joined " + clinicName,
                            List.of("Hi " + user.getFirstName() + ",",
                                    clinicName + " has added you to their team on ClinicQ. "
                                            + "Log in with your existing account and pick " + clinicName + " to start."),
                            "Log in to ClinicQ",
                            loginUrl,
                            "You're getting this because a clinic admin added your email to their staff."));
        } else {
            sendInvitation(user, clinicName);
        }
        return StaffResponse.from(membership);
    }

    /** A new link for someone who hasn't set a password yet; the previous link stops working. */
    @Transactional
    public void resendInvitation(Long clinicId, Long userId) {
        String clinicName = clinicService.getById(clinicId).name();
        ClinicMembership membership = clinicMembershipRepository.findByUserIdAndClinicId(userId, clinicId)
                .orElseThrow(() -> new NotFoundException("Staff member", userId));

        User user = membership.getUser();
        if (user.canLogIn()) {
            throw new BusinessException("This person has already accepted their invitation.");
        }
        sendInvitation(user, clinicName);
    }

    /** Sets the password from a valid link, uses the link up, and logs the person in. */
    @Transactional
    public LoginResult<AuthResponse> acceptInvitation(AcceptInviteRequest request) {
        Instant now = clock.instant();
        AccountToken link = accountTokenRepository.findByTokenHash(SecureTokens.sha256Token(request.token()))
                .filter(t -> t.getPurpose() == TokenPurpose.INVITE)
                .filter(t -> t.isUsable(now))
                .orElseThrow(() -> new BusinessException(INVALID_LINK));

        PasswordPolicy.checkPassword(request.password());

        User user = link.getUser();
        user.changePassword(passwordEncoder.encode(request.password()));
        link.markUsed(now);                     // only this POST uses the link up, never opening it
        return authService.issueTokens(user);
    }

    private void sendInvitation(User user, String clinicName) {
        accountTokenRepository.deleteUnused(user.getId(), TokenPurpose.INVITE);

        String token = SecureTokens.newToken();                          // goes in the email only
        accountTokenRepository.save(AccountToken.invite(
                user, SecureTokens.sha256Token(token), clock.instant(), INVITE_VALID_FOR));   // only the hash is stored

        String link = baseUrl + "/accept-invite?token=" + token;
        String subject = "You're invited to join " + clinicName + " on ClinicQ";
        String text = """
        Hi %s,

        %s has added you to their team on ClinicQ. Set your password to get started:

        %s

        This link works for 72 hours and can be used once. If you weren't expecting this email, you can ignore it.
        """.formatted(user.getFirstName(), clinicName, link);
        String html = EmailLayout.withButton(
                "You're invited to join " + clinicName,
                List.of("Hi " + user.getFirstName() + ",",
                        clinicName + " has added you to their team on ClinicQ. Set your password to get started."),
                "Set your password",
                link,
                "This link works for 72 hours and can be used once. If you weren't expecting this email, you can ignore it.");
        requestEmail(user, subject, text, html);
    }

    private void requestEmail(User user, String subject, String text, String html) {
        events.publishEvent(new EmailRequestedEvent(new EmailMessage(user.getEmail(), subject, text, html)));
    }

}

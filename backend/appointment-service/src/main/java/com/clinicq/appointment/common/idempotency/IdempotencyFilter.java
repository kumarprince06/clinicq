package com.clinicq.appointment.common.idempotency;

import com.clinicq.appointment.common.config.WebConfig;
import com.clinicq.appointment.common.security.SecureTokens;
import com.clinicq.appointment.common.web.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * ADR-015: a retried POST (a double tap, a flaky mobile network) must not act twice.
 * The first response to (user, Idempotency-Key) is stored for 24 hours and replayed for the same request.
 * Added to the security chain after authorization (SecurityConfig), so the user is already known.
 */
@RequiredArgsConstructor
public class IdempotencyFilter extends OncePerRequestFilter {

    public static final String HEADER = "Idempotency-Key";
    public static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private static final Duration KEEP_FOR = Duration.ofHours(24);
    private static final Pattern VALID_KEY = Pattern.compile("[A-Za-z0-9_-]{8,64}");
    private static final AntPathMatcher PATHS = new AntPathMatcher();

    /**
     * POST endpoints that need a key. Confirming a booking joins in the next PR.
     */
    private static final List<String> PROTECTED = List.of(
            WebConfig.API_PREFIX + "/clinics/*/holds",
            WebConfig.API_PREFIX + "/clinics/*/appointments");


    private final IdempotencyStore store;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || PROTECTED.stream().noneMatch(pattern -> PATHS.match(pattern, request.getRequestURI()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            chain.doFilter(request, response);     // not signed in: security answers 401
            return;
        }
        long userId = Long.parseLong(auth.getName());   // the JWT's subject

        String key = request.getHeader(HEADER);
        if (key == null || !VALID_KEY.matcher(key).matches()) {
            writeError(response, HttpStatus.BAD_REQUEST,
                    "Send an Idempotency-Key header (8 to 64 letters, digits, - or _), so a retry can't act twice.");
            return;
        }

        byte[] body = request.getInputStream().readAllBytes();
        String requestHash = SecureTokens.sha256Token(
                request.getMethod() + " " + request.getRequestURI() + "\n" + new String(body, StandardCharsets.UTF_8));
        Instant now = clock.instant();

        Optional<IdempotencyStore.Stored> stored = store.find(userId, key, now);
        if (stored.isPresent()) {
            if (!stored.get().requestHash().equals(requestHash)) {
                writeError(response, HttpStatus.UNPROCESSABLE_CONTENT,
                        "This Idempotency-Key was already used for a different request. Use a new key.");
                return;
            }
            replay(response, stored.get());
            return;
        }

        ContentCachingResponseWrapper captured = new ContentCachingResponseWrapper(response);
        chain.doFilter(new CachedBodyRequest(request, body), captured);
        if (captured.getStatus() < 500) {   // a server error may succeed on retry, so don't pin it
            store.save(userId, key, requestHash, captured.getStatus(),
                    new String(captured.getContentAsByteArray(), StandardCharsets.UTF_8), now.plus(KEEP_FOR));
        }
        captured.copyBodyToResponse();
    }

    private void replay(HttpServletResponse response, IdempotencyStore.Stored stored) throws IOException {
        response.setStatus(stored.status());
        response.setHeader(REPLAYED_HEADER, "true");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(stored.body());
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), ApiResponse.error(message));
    }
}
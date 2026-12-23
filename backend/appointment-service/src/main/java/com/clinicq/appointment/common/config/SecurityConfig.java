package com.clinicq.appointment.common.config;

import com.clinicq.appointment.common.idempotency.IdempotencyFilter;
import com.clinicq.appointment.common.idempotency.IdempotencyStore;
import com.clinicq.appointment.common.security.JsonAuthenticationEntryPoint;
import com.clinicq.appointment.common.security.JwtClaims;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String API = WebConfig.API_PREFIX;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JsonAuthenticationEntryPoint authenticationEntryPoint,
                                                   IdempotencyStore idempotencyStore,
                                                   ObjectMapper objectMapper,
                                                   Clock clock
    ) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable) // tokens go in a header, not cookies, so CSRF can't happen
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).authorizeHttpRequests(auth -> auth
                        // Public: No API exists
                        .requestMatchers(HttpMethod.POST,
                                API + "/auth/register",
                                API + "/auth/login",
                                API + "/auth/accept-invite",
                                API + "/auth/refresh",
                                API + "/auth/logout",
                                API + "/clinics").permitAll()
                        // Public reads for patients (inactive doctors are checked in the controller)
                        .requestMatchers(HttpMethod.GET,
                                API + "/clinics",
                                API + "/clinics/*",
                                API + "/clinics/*/doctors",
                                API + "/clinics/*/doctors/*",
                                API + "/clinics/*/doctors/*/slots",
                                API + "/specialties").permitAll()
                        // API docs, health, and Spring's error page (else every error would turn into 401)
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/health",
                                "/actuator/info",
                                "/error").permitAll()
                        // Everything else needs a valid token; permissions are checked on each method
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(authenticationEntryPoint))   // no token
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)            // bad or expired token
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        http.addFilterAfter(new IdempotencyFilter(idempotencyStore, objectMapper, clock), AuthorizationFilter.class);
        return http.build();
    }

    /**
     * Lets @RequiresPermission fill '{value}' in its @PreAuthorize expression.
     */
    @Bean
    static AnnotationTemplateExpressionDefaults annotationTemplateExpressionDefaults() {
        return new AnnotationTemplateExpressionDefaults();
    }

    /**
     * Turns a verified JWT into Spring's Authentication. The token's "permissions" claim becomes the
     * authorities, as-is ("DOCTOR_CREATE", not "SCOPE_DOCTOR_CREATE"). Account tokens have no
     * permissions claim, so they get no authorities.
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(JwtClaims.PERMISSIONS);   // default would be "scope" / "scp"
        authorities.setAuthorityPrefix("");                           // default would be "SCOPE_"

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    // BCrypt by default; stored hashes look like "{bcrypt}$2a$10$...", so the algorithm can change later
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}

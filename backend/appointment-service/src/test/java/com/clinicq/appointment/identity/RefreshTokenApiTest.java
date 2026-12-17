package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.identity.controller.RefreshCookies;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Refresh tokens (ADR-013): the cookie, rotation, reuse detection, expiry, logout, fresh data on refresh. */
class RefreshTokenApiTest extends BaseIntegrationTest {

    private static final String COOKIE = RefreshCookies.NAME;
    // The first clinic signed up in each test gets this admin (see BaseIntegrationTest.signupBody)
    private static final String ADMIN_EMAIL = "admin1@clinicq.test";
    private static final String ADMIN_PASSWORD = "clinic-pass-2026";

    @Autowired
    private JwtDecoder jwtDecoder;

    private long clinicId;

    @BeforeEach
    void createTheClinic() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
    }

    // ---------------------------------------------------------------- the cookie

    @Test
    void login_setsAnHttpOnlyRefreshCookie_andNeverPutsItInTheBody() throws Exception {
        MvcResult result = login();

        String setCookie = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie)
                .startsWith(COOKIE + "=")
                .contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth", "Max-Age=604800");  // 7 days
        assertThat(result.getResponse().getContentAsString()).doesNotContain(cookieFrom(result));
    }

    // ---------------------------------------------------------------- rotation

    @Test
    void refresh_givesANewAccessToken_andRotatesTheCookie() throws Exception {
        String first = cookieFrom(login());

        MvcResult refreshed = refresh(first)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.clinicId", is((int) clinicId)))     // still the same clinic
                .andReturn();

        assertThat(cookieFrom(refreshed)).isNotEqualTo(first);
    }

    @Test
    void reusingAnOldRefreshToken_endsTheWholeLogin() throws Exception {
        String first = cookieFrom(login());
        String second = cookieFrom(refresh(first).andExpect(status().isOk()).andReturn());

        refresh(first).andExpect(status().isUnauthorized());      // a used token again: someone has a copy
        refresh(second).andExpect(status().isUnauthorized());     // so the newer token of that login dies too
    }

    // ---------------------------------------------------------------- 401 cases

    @Test
    void refresh_withoutOrWithAnUnknownCookie_returns401() throws Exception {
        refresh(null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Your login has expired. Please log in again.")));
        refresh("never-issued").andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_afterSevenIdleDays_returns401() throws Exception {
        String cookie = cookieFrom(login());
        jdbcTemplate.update("update refresh_tokens set expires_at = now() - interval '1 minute'");

        refresh(cookie).andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- logout

    @Test
    void logout_endsTheLogin_andDeletesTheCookie() throws Exception {
        String cookie = cookieFrom(login());

        logout(cookie)
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
        refresh(cookie).andExpect(status().isUnauthorized());
    }

    @Test
    void logout_endsOnlyThatLogin() throws Exception {
        String laptop = cookieFrom(login());
        String phone = cookieFrom(login());

        logout(laptop).andExpect(status().isNoContent());

        refresh(phone).andExpect(status().isOk());              // another device stays logged in
    }

    @Test
    void logout_withoutACookie_stillSucceeds() throws Exception {
        logout(null).andExpect(status().isNoContent());
    }

    // ---------------------------------------------------------------- fresh data on every refresh

    @Test
    void removedStaff_getAnAccountTokenOnTheirNextRefresh() throws Exception {
        Staff receptionist = inviteAndAccept("RECEPTIONIST");
        mockMvc.perform(delete(API + "/clinics/{c}/staff/{u}", clinicId, receptionist.userId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken(clinicId))))
                .andExpect(status().isNoContent());

        refresh(receptionist.cookie())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", nullValue()))      // logged in, but no clinic any more
                .andExpect(jsonPath("$.data.memberships", hasSize(0)));
    }

    @Test
    void refresh_picksUpPermissionChanges() throws Exception {
        Staff receptionist = inviteAndAccept("RECEPTIONIST");
        mockMvc.perform(put(API + "/clinics/{c}/role-permissions/RECEPTIONIST", clinicId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken(clinicId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissions\":[\"DOCTOR_READ\"]}"))
                .andExpect(status().isOk());

        String body = refresh(receptionist.cookie())
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String accessToken = JsonPath.read(body, "$.data.accessToken");

        assertThat(jwtDecoder.decode(accessToken).getClaimAsStringList("permissions"))
                .containsExactly("DOCTOR_READ");
    }

    // ---------------------------------------------------------------- helpers

    private record Staff(long userId, String cookie) {
    }

    private MvcResult login() throws Exception {
        return mockMvc.perform(post(API + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
    }

    private ResultActions refresh(String cookie) throws Exception {
        return mockMvc.perform(withCookie(post(API + "/auth/refresh"), cookie));
    }

    private ResultActions logout(String cookie) throws Exception {
        return mockMvc.perform(withCookie(post(API + "/auth/logout"), cookie));
    }

    private static MockHttpServletRequestBuilder withCookie(MockHttpServletRequestBuilder request, String cookie) {
        return cookie == null ? request : request.cookie(new Cookie(COOKIE, cookie));
    }

    /** The admin invites someone, they accept, and we keep their user id and refresh cookie. */
    private Staff inviteAndAccept(String role) throws Exception {
        String added = mockMvc.perform(post(API + "/clinics/{id}/staff", clinicId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken(clinicId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Riya","lastName":"Sen","email":"riya@clinicq.test",
                                 "phone":"+919811111111","role":"%s"}
                                """.formatted(role)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long userId = ((Number) JsonPath.read(added, "$.data.userId")).longValue();

        MvcResult accepted = mockMvc.perform(post(API + "/auth/accept-invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","password":"riya-pass-2026"}
                                """.formatted(emails.lastToken())))
                .andExpect(status().isOk())
                .andReturn();
        return new Staff(userId, cookieFrom(accepted));
    }

    private static String cookieFrom(MvcResult result) {
        Cookie cookie = result.getResponse().getCookie(COOKIE);
        assertThat(cookie).as("response should set the %s cookie", COOKIE).isNotNull();
        return cookie.getValue();
    }
}
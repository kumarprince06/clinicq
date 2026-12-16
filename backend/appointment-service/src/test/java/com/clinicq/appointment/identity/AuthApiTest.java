package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.common.security.Permission;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthApiTest extends BaseIntegrationTest {

    private static final String REGISTER = API + "/auth/register";
    private static final String LOGIN = API + "/auth/login";
    private static final String PASSWORD = "clinic-pass-2026";
    private static final String INVALID = "Invalid email or password";
    private static final String LOCKED = "Too many failed attempts. Try again in 15 minutes.";

    @Autowired
    private JwtDecoder jwtDecoder;

    // ====================================== Register =======================================

    @Test
    void register_returns201WithAccountToken() throws Exception {
        register("Rahul@Gmail.com", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.expiresAt", notNullValue()))
                .andExpect(jsonPath("$.data.clinicId", nullValue()))
                .andExpect(jsonPath("$.data.role", nullValue()))
                .andExpect(jsonPath("$.data.memberships", hasSize(0)));
    }

    @Test
    void register_storesLowercaseEmail_realPhone_andBcryptHash() throws Exception {
        register("Rahul@Gmail.com", PASSWORD).andExpect(status().isCreated());

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "select email, phone, password_hash, failed_logins from users where id = 1");
        assertThat(row.get("email")).isEqualTo("rahul@gmail.com");
        assertThat(row.get("phone")).isEqualTo("+919876543210");         // not the password!
        assertThat((String) row.get("password_hash")).startsWith("{bcrypt}$2a$");
        assertThat((String) row.get("password_hash")).doesNotContain(PASSWORD);
        assertThat(row.get("failed_logins")).isEqualTo(0);
    }

    @Test
    void register_tokenIdentifiesTheNewUser() throws Exception {
        String token = tokenFrom(register("rahul@gmail.com", PASSWORD));

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("clinicq");
        assertThat(jwt.hasClaim("clinic_id")).isFalse();
    }

    @Test
    void register_sameEmailDifferentCase_returns422() throws Exception {
        register("rahul@gmail.com", PASSWORD).andExpect(status().isCreated());

        register("RAHUL@GMAIL.COM", PASSWORD)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("An account with this email already exists.")));
    }

    @Test
    void register_commonPassword_returns422() throws Exception {
        register("rahul@gmail.com", "Password123")
                .andExpect(status().isUnprocessableContent());
        assertThat(userCount()).isZero();
    }

    @Test
    void register_shortPassword_returns400() throws Exception {
        register("rahul@gmail.com", "short1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("password")));
    }

    @Test
    void register_phoneNotInInternationalFormat_returns400() throws Exception {
        mockMvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Rahul","lastName":"Sharma","email":"rahul@gmail.com",
                         "phone":"9876543210","password":"%s"}
                        """.formatted(PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("phone")));
    }

    // ====================================== Login =======================================

    @Test
    void login_withoutClinics_returnsAccountToken() throws Exception {
        register("rahul@gmail.com", PASSWORD);

        login("rahul@gmail.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.clinicId", nullValue()))
                .andExpect(jsonPath("$.data.memberships", hasSize(0)));
    }

    @Test
    void login_emailIsCaseInsensitive() throws Exception {
        register("rahul@gmail.com", PASSWORD);

        login("RAHUL@Gmail.COM", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void login_wrongPassword_returns401_andCountsTheFailure() throws Exception {
        register("rahul@gmail.com", PASSWORD);

        login("rahul@gmail.com", "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is(INVALID)));

        // Proves noRollbackFor: the exception did not undo failedLogins++
        assertThat(failedLogins(1)).isEqualTo(1);
    }

    @Test
    void login_unknownEmail_returnsTheSameMessageAsWrongPassword() throws Exception {
        login("nobody@gmail.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is(INVALID)));
    }

    @Test
    void login_invitedUserWithoutPassword_returns401() throws Exception {
        jdbcTemplate.update("""
                insert into users (first_name, last_name, email, phone)
                values ('Asha', 'Rao', 'asha@gmail.com', '+919800000000')
                """);

        login("asha@gmail.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is(INVALID)));
    }

    @Test
    void login_fiveWrongPasswords_locksTheAccount_evenForTheRightPassword() throws Exception {
        register("rahul@gmail.com", PASSWORD);

        for (int i = 0; i < 5; i++) {
            login("rahul@gmail.com", "wrong-password").andExpect(status().isUnauthorized());
        }

        login("rahul@gmail.com", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is(LOCKED)));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "select failed_logins, locked_until from users where id = 1");
        assertThat(row.get("failed_logins")).isEqualTo(0);      // counter restarts once locked
        assertThat(row.get("locked_until")).isNotNull();
    }

    @Test
    void login_afterTheLockHasExpired_succeeds() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        jdbcTemplate.update("update users set locked_until = now() - interval '1 minute' where id = 1");

        login("rahul@gmail.com", PASSWORD).andExpect(status().isOk());

        assertThat(jdbcTemplate.queryForObject("select locked_until from users where id = 1", Object.class)).isNull();
    }

    @Test
    void login_success_resetsEarlierFailures() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        login("rahul@gmail.com", "wrong-password");
        login("rahul@gmail.com", "wrong-password");

        login("rahul@gmail.com", PASSWORD).andExpect(status().isOk());

        assertThat(failedLogins(1)).isZero();
    }

    // ================================ Login: which token =================================

    @Test
    void login_withOneClinic_returnsClinicToken_withThatClinicsPermissions() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        jdbcTemplate.update("delete from clinic_role_permissions where clinic_id = ?", clinicId);
        addMembership(1, clinicId, "DOCTOR");
        grant(clinicId, "DOCTOR", "SCHEDULE_READ");
        grant(clinicId, "DOCTOR", "DOCTOR_READ");
        grant(clinicId, "RECEPTIONIST", "LEAVE_CREATE");   // another role's permission: must not appear

        String token = tokenFrom(login("rahul@gmail.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", is((int) clinicId)))
                .andExpect(jsonPath("$.data.role", is("DOCTOR")))
                .andExpect(jsonPath("$.data.memberships", hasSize(1)))
                .andExpect(jsonPath("$.data.memberships[0].clinicName", is("Sharma Clinic"))));

        Jwt jwt = jwtDecoder.decode(token);
        assertThat(((Number) jwt.getClaim("clinic_id")).longValue()).isEqualTo(clinicId);
        assertThat(jwt.getClaimAsString("role")).isEqualTo("DOCTOR");
        assertThat(jwt.getClaimAsStringList("permissions")).containsExactly("DOCTOR_READ", "SCHEDULE_READ");
    }

    @Test
    void login_asClinicAdmin_getsEveryPermission() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        addMembership(1, clinicId, "CLINIC_ADMIN");

        String token = tokenFrom(login("rahul@gmail.com", PASSWORD).andExpect(status().isOk()));

        assertThat(jwtDecoder.decode(token).getClaimAsStringList("permissions"))
                .hasSize(Permission.values().length);
    }

    @Test
    void login_withSeveralClinics_returnsAccountToken_andClinicsSortedByName() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long zeta = createClinic("Zeta Care", "Asia/Kolkata");
        long apollo = createClinic("Apollo Clinic", "Asia/Kolkata");
        addMembership(1, zeta, "DOCTOR");
        addMembership(1, apollo, "CLINIC_ADMIN");

        String token = tokenFrom(login("rahul@gmail.com", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", nullValue()))
                .andExpect(jsonPath("$.data.memberships[*].clinicName", contains("Apollo Clinic", "Zeta Care")))
                .andExpect(jsonPath("$.data.memberships[*].role", contains("CLINIC_ADMIN", "DOCTOR"))));

        assertThat(jwtDecoder.decode(token).hasClaim("clinic_id")).isFalse();
    }

    // ================================ Select clinic / me =================================

    @Test
    void selectClinic_withoutToken_returns401() throws Exception {
        mockMvc.perform(post(API + "/auth/select-clinic").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clinicId\":1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void selectClinic_returnsClinicToken_forAClinicYouBelongTo() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long zeta = createClinic("Zeta Care", "Asia/Kolkata");
        long apollo = createClinic("Apollo Clinic", "Asia/Kolkata");
        addMembership(1, zeta, "DOCTOR");
        addMembership(1, apollo, "CLINIC_ADMIN");
        String accountToken = tokenFrom(login("rahul@gmail.com", PASSWORD));

        String clinicToken = tokenFrom(mockMvc.perform(post(API + "/auth/select-clinic")
                        .header("Authorization", "Bearer " + accountToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clinicId\":" + zeta + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", is((int) zeta)))
                .andExpect(jsonPath("$.data.role", is("DOCTOR")))
                .andExpect(jsonPath("$.data.memberships", hasSize(2))));

        assertThat(((Number) jwtDecoder.decode(clinicToken).getClaim("clinic_id")).longValue()).isEqualTo(zeta);
    }

    @Test
    void selectClinic_forAClinicYouDontBelongTo_returns403() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long other = createClinic("Other Clinic", "Asia/Kolkata");
        String token = tokenFrom(login("rahul@gmail.com", PASSWORD));

        mockMvc.perform(post(API + "/auth/select-clinic")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clinicId\":" + other + "}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("You are not a member of this clinic")));
    }

    @Test
    void me_withAccountToken_returnsThePerson_withoutClinic() throws Exception {
        String token = tokenFrom(register("rahul@gmail.com", PASSWORD));

        mockMvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is(1)))
                .andExpect(jsonPath("$.data.email", is("rahul@gmail.com")))
                .andExpect(jsonPath("$.data.phone", is("+919876543210")))
                .andExpect(jsonPath("$.data.clinicId", nullValue()))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    void me_withClinicToken_returnsTheClinicAndRole() throws Exception {
        register("rahul@gmail.com", PASSWORD);
        long clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        addMembership(1, clinicId, "RECEPTIONIST");
        String token = tokenFrom(login("rahul@gmail.com", PASSWORD));   // one clinic → clinic token

        mockMvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", is((int) clinicId)))
                .andExpect(jsonPath("$.data.role", is("RECEPTIONIST")));
    }

    @Test
    void me_withTamperedToken_returns401() throws Exception {
        String token = tokenFrom(register("rahul@gmail.com", PASSWORD));

        mockMvc.perform(get(API + "/auth/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    // ====================================== Helpers =======================================

    private ResultActions register(String email, String password) throws Exception {
        return mockMvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON).content("""
                {"firstName":"Rahul","lastName":"Sharma","email":"%s",
                 "phone":"+919876543210","password":"%s"}
                """.formatted(email, password)));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"%s"}
                """.formatted(email, password)));
    }

    private String tokenFrom(ResultActions result) throws Exception {
        String body = result.andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    private void addMembership(long userId, long clinicId, String role) {
        jdbcTemplate.update("insert into clinic_memberships (user_id, clinic_id, role) values (?, ?, ?)",
                userId, clinicId, role);
    }

    private void grant(long clinicId, String role, String permission) {
        jdbcTemplate.update("insert into clinic_role_permissions (clinic_id, role, permission) values (?, ?, ?)",
                clinicId, role, permission);
    }

    private int failedLogins(long userId) {
        return jdbcTemplate.queryForObject("select failed_logins from users where id = ?", Integer.class, userId);
    }

    private int userCount() {
        return jdbcTemplate.queryForObject("select count(*) from users", Integer.class);
    }
}
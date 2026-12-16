package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.common.email.CapturingEmailSender;
import com.clinicq.appointment.common.email.EmailMessage;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Adding staff by email, invitation links, resending and accepting (ADR-012), end to end. */
class InvitationApiTest extends BaseIntegrationTest {

    private static final String INVALID_LINK =
            "This invitation link is invalid or has expired. Ask your clinic to send a new one.";
    private static final String PASSWORD = "zoya-pass-2026";

    @Autowired
    private CapturingEmailSender emails;

    private long clinicId;

    @BeforeEach
    void createClinicAndClearEmails() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        emails.clear();                 // the shared sender still holds emails from earlier tests
        actAsAdminOf(clinicId);
    }

    // ---------------------------------------------------------------- adding staff

    @Test
    void addNewPerson_returns201Invited_andEmailsALink() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message", is("Staff member added")))
                .andExpect(jsonPath("$.data.userId", notNullValue()))
                .andExpect(jsonPath("$.data.email", is("zoya@clinicq.test")))
                .andExpect(jsonPath("$.data.role", is("DOCTOR")))
                .andExpect(jsonPath("$.data.status", is("INVITED")));

        assertThat(emails.sent()).hasSize(1);
        EmailMessage email = emails.last();
        assertThat(email.to()).isEqualTo("zoya@clinicq.test");
        assertThat(email.subject()).isEqualTo("You're invited to join Sharma Clinic on ClinicQ");
        assertThat(email.body()).contains("/accept-invite?token=");
        assertThat(email.html()).contains("Set your password");
    }

    @Test
    void addNewPerson_createsAnAccountWithoutAPassword() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());

        String hash = jdbcTemplate.queryForObject(
                "select password_hash from users where email = 'zoya@clinicq.test'", String.class);
        assertThat(hash).isNull();      // nobody, not even the admin, ever knew a password
    }

    @Test
    void tokens_areUrlSafe_andOnlyTheirHashIsStored() throws Exception {
        for (int i = 0; i < 20; i++) {
            addStaff(clinicId, "person" + i + "@clinicq.test", "DOCTOR").andExpect(status().isCreated());
            String token = emails.lastToken();

            assertThat(token).matches("[A-Za-z0-9_-]{43}");      // no + / = that break in a URL
            Integer rawStored = jdbcTemplate.queryForObject(
                    "select count(*) from account_tokens where token_hash = ?", Integer.class, token);
            assertThat(rawStored).isZero();                      // the raw token is never saved
        }
        Integer hashes = jdbcTemplate.queryForObject(
                "select count(*) from account_tokens where length(token_hash) = 64", Integer.class);
        assertThat(hashes).isEqualTo(20);
    }

    @Test
    void addSameEmailInDifferentCase_findsTheSamePerson() throws Exception {
        addStaff(clinicId, "Zoya@ClinicQ.TEST", "DOCTOR").andExpect(status().isCreated());
        long secondClinic = createClinic("Second Clinic", "Asia/Kolkata");
        actAsAdminOf(secondClinic);

        addStaff(secondClinic, "zoya@clinicq.test", "RECEPTIONIST").andExpect(status().isCreated());

        Integer users = jdbcTemplate.queryForObject(
                "select count(*) from users where email = 'zoya@clinicq.test'", Integer.class);
        assertThat(users).isEqualTo(1);
    }

    @Test
    void addExistingAccount_returns201Active_andSendsANoticeWithoutALink() throws Exception {
        register("ravi@clinicq.test", "Ravi");

        addStaff(clinicId, "ravi@clinicq.test", "RECEPTIONIST")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status", is("ACTIVE")))
                .andExpect(jsonPath("$.data.firstName", is("Ravi")));   // the admin typed "Zoya"; Ravi owns his profile

        EmailMessage email = emails.last();
        assertThat(email.subject()).isEqualTo("You've been added to Sharma Clinic on ClinicQ");
        assertThat(email.body()).doesNotContain("token=");
        assertThat(jdbcTemplate.queryForObject("select count(*) from account_tokens", Integer.class)).isZero();
    }

    @Test
    void addSomeoneAlreadyOnTheStaff_returns422() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());

        addStaff(clinicId, "ZOYA@clinicq.test", "RECEPTIONIST")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("This person is already on this clinic's staff.")));
    }

    @Test
    void addToMissingClinic_returns404_andSendsNothing() throws Exception {
        addStaff(999_999L, "zoya@clinicq.test", "DOCTOR").andExpect(status().isNotFound());

        assertThat(emails.sent()).isEmpty();
        assertThat(jdbcTemplate.queryForObject("select count(*) from users where email = 'zoya@clinicq.test'",
                Integer.class)).isZero();
    }

    @Test
    void addWithInvalidFields_returns400_andSendsNothing() throws Exception {
        mockMvc.perform(post(API + "/clinics/{id}/staff", clinicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"Khan","email":"not-an-email","phone":"98111","role":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(4)));

        assertThat(emails.sent()).isEmpty();
    }



    @Test
    void addToAnotherClinic_returns403_andSendsNothing() throws Exception {
        addStaff(999_999L, "zoya@clinicq.test", "DOCTOR").andExpect(status().isForbidden());

        assertThat(emails.sent()).isEmpty();
        assertThat(jdbcTemplate.queryForObject("select count(*) from users where email = 'zoya@clinicq.test'",
                Integer.class)).isZero();
    }

    // ---------------------------------------------------------------- accepting

    @Test
    void accept_setsPassword_andLogsInWithAClinicToken() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());

        accept(emails.lastToken(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Invitation accepted")))
                .andExpect(jsonPath("$.data.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.clinicId", is((int) clinicId)))     // one clinic → straight in
                .andExpect(jsonPath("$.data.role", is("DOCTOR")));

        login("zoya@clinicq.test", PASSWORD).andExpect(status().isOk());       // the password really works
    }

    @Test
    void accept_twice_returns422_andTheFirstPasswordStays() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());
        String token = emails.lastToken();
        accept(token, PASSWORD).andExpect(status().isOk());

        accept(token, "another-pass-2026")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is(INVALID_LINK)));

        login("zoya@clinicq.test", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void accept_expiredLink_returns422() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());
        jdbcTemplate.update("update account_tokens set expires_at = now() - interval '1 minute'");

        accept(emails.lastToken(), PASSWORD)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is(INVALID_LINK)));
    }

    @Test
    void accept_madeUpToken_returns422_withTheSameMessage() throws Exception {
        accept("this-token-was-never-issued", PASSWORD)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is(INVALID_LINK)));     // same as expired or used: no hints
    }

    @Test
    void accept_commonPassword_returns422_andTheLinkStillWorks() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());
        String token = emails.lastToken();

        accept(token, "Password123").andExpect(status().isUnprocessableContent());
        accept(token, PASSWORD).andExpect(status().isOk());     // the failed attempt rolled back
    }

    @Test
    void accept_shortPassword_returns400() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());

        accept(emails.lastToken(), "short1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("password")));
    }

    @Test
    void invitedAtASecondClinic_oldLinkStops_newLinkGivesAnAccountToken() throws Exception {
        addStaff(clinicId, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());
        String firstToken = emails.lastToken();
        long secondClinic = createClinic("Second Clinic", "Asia/Kolkata");
        actAsAdminOf(secondClinic);
        addStaff(secondClinic, "zoya@clinicq.test", "DOCTOR").andExpect(status().isCreated());
        String secondToken = emails.lastToken();

        assertThat(secondToken).isNotEqualTo(firstToken);
        accept(firstToken, PASSWORD).andExpect(status().isUnprocessableContent());
        accept(secondToken, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.clinicId", nullValue()))           // two clinics → pick one next
                .andExpect(jsonPath("$.data.memberships", hasSize(2)));
    }

    // ---------------------------------------------------------------- resending

    @Test
    void resend_returns204_newLinkWorks_oldLinkStops() throws Exception {
        long userId = userIdFrom(addStaff(clinicId, "zoya@clinicq.test", "DOCTOR"));
        String oldToken = emails.lastToken();

        resend(clinicId, userId).andExpect(status().isNoContent());
        String newToken = emails.lastToken();

        assertThat(emails.sent()).hasSize(2);
        assertThat(newToken).isNotEqualTo(oldToken);
        assertThat(jdbcTemplate.queryForObject("select count(*) from account_tokens", Integer.class))
                .isEqualTo(1);                                       // the old row was deleted, not kept
        accept(oldToken, PASSWORD).andExpect(status().isUnprocessableContent());
        accept(newToken, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void resend_afterAccepting_returns422() throws Exception {
        long userId = userIdFrom(addStaff(clinicId, "zoya@clinicq.test", "DOCTOR"));
        accept(emails.lastToken(), PASSWORD).andExpect(status().isOk());

        resend(clinicId, userId)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("This person has already accepted their invitation.")));
    }

    @Test
    void resend_forSomeoneNotOnThisClinicsStaff_returns404() throws Exception {
        long userId = userIdFrom(addStaff(clinicId, "zoya@clinicq.test", "DOCTOR"));
        long otherClinic = createClinic("Second Clinic", "Asia/Kolkata");
        actAsAdminOf(otherClinic);

        resend(otherClinic, userId).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions addStaff(long clinic, String email, String role) throws Exception {
        return mockMvc.perform(post(API + "/clinics/{id}/staff", clinic)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"firstName":"Zoya","lastName":"Khan","email":"%s","phone":"+919811111111","role":"%s"}
                        """.formatted(email, role)));
    }

    private ResultActions accept(String token, String password) throws Exception {
        return mockMvc.perform(post(API + "/auth/accept-invite")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"token":"%s","password":"%s"}
                        """.formatted(token, password)));
    }

    private ResultActions resend(long clinic, long userId) throws Exception {
        return mockMvc.perform(post(API + "/clinics/{c}/staff/{u}/resend-invite", clinic, userId));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post(API + "/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"%s"}
                        """.formatted(email, password)));
    }

    private void register(String email, String firstName) throws Exception {
        mockMvc.perform(post(API + "/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"%s","lastName":"Verma","email":"%s",
                                 "phone":"+919822222222","password":"ravi-pass-2026"}
                                """.formatted(firstName, email)))
                .andExpect(status().isCreated());
    }

    private long userIdFrom(ResultActions result) throws Exception {
        String json = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.data.userId")).longValue();
    }
}
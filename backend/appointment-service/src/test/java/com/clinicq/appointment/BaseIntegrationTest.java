package com.clinicq.appointment;

import com.clinicq.appointment.common.email.CapturingEmailSender;
import com.clinicq.appointment.common.email.TestEmailConfig;
import com.clinicq.appointment.identity.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base for all integration tests: the full app + real PostgreSQL (Testcontainers).
 * Every subclass shares ONE Spring context and ONE container (same config → cached context).
 * Requests use real tokens from the real API: signup gives each clinic an admin token.
 */
@SpringBootTest(properties = "clinicq.slots.generation-enabled=false")
@Import({TestcontainersConfiguration.class, TestEmailConfig.class})
public abstract class BaseIntegrationTest {

    protected static final String API = "/api/v1";

    protected MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected CapturingEmailSender emails;

    /** Admin token per clinic, saved at signup. */
    private final Map<Long, String> adminTokens = new HashMap<>();

    @BeforeEach
    void setUp() {
        mockMvc = buildMockMvc(null);
        // Each test starts with empty tables and ids from 1; flyway_schema_history is kept
        jdbcTemplate.execute(
                "TRUNCATE TABLE slots, leaves, schedules, doctors, users, clinics RESTART IDENTITY CASCADE");
        emails.clear();     // one shared sender for all tests
    }

    // ---------- helpers: create data through the real API, return the new id ----------

    private int signupCounter = 0;

    /** Signs up a clinic in Bengaluru with the given name and timezone; returns the clinic id. */
    protected long createClinic(String name, String timezone) throws Exception {
        return signupClinic("""
                {"name":"%s","area":"Indiranagar","city":"Bengaluru","timezone":"%s"}
                """.formatted(name, timezone));
    }

    /** Signs up a clinic with a fresh admin; returns the clinic id and remembers the admin's token. */
    protected long signupClinic(String clinicJson) throws Exception {
        String response = mockMvc.perform(post(API + "/clinics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(clinicJson)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long clinicId = ((Number) JsonPath.read(response, "$.data.clinic.id")).longValue();
        adminTokens.put(clinicId, JsonPath.read(response, "$.data.auth.accessToken"));
        return clinicId;
    }

    /** A full signup body: the given clinic object plus a valid admin with a unique email and phone. */
    protected String signupBody(String clinicJson) {
        signupCounter++;
        return """
                {"clinic": %s,
                 "admin": {"firstName":"Admin","lastName":"Test","email":"admin%d@clinicq.test",
                           "phone":"+91980000%04d","password":"clinic-pass-2026"}}
                """.formatted(clinicJson, signupCounter, signupCounter);
    }

    /** Creates a doctor as the clinic's admin, so it works whether or not the test called actAs. */
    protected long createDoctor(long clinicId, String lastName, String specialty) throws Exception {
        String body = """
                {"firstName":"Test","lastName":"%s","specialty":"%s"}
                """.formatted(lastName, specialty);
        return postAndReturnId(API + "/clinics/" + clinicId + "/doctors", body, adminToken(clinicId));
    }

    protected long postAndReturnId(String url, String json, String token) throws Exception {
        String response = mockMvc.perform(post(url)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.data.id")).longValue();
    }

    // ---------- helpers: tokens ----------

    private int staffCounter = 0;

    /** The token of the admin who signed up this clinic. */
    protected String adminToken(long clinicId) {
        String token = adminTokens.get(clinicId);
        if (token == null) {
            throw new IllegalStateException("No admin token for clinic " + clinicId + ": create it with createClinic");
        }
        return token;
    }

    /**
     * A real clinic token for a new DOCTOR or RECEPTIONIST at this clinic: the admin adds them,
     * the invitation is accepted, and the response's token is returned. Their permissions are the
     * clinic's current ones for that role.
     */
    protected String staffToken(long clinicId, Role role) throws Exception {
        staffCounter++;
        String email = role.name().toLowerCase() + staffCounter + "@clinicq.test";
        mockMvc.perform(post(API + "/clinics/{id}/staff", clinicId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(adminToken(clinicId)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Staff","lastName":"Test","email":"%s","phone":"+919811111111","role":"%s"}
                                """.formatted(email, role)))
                .andExpect(status().isCreated());

        String response = mockMvc.perform(post(API + "/auth/accept-invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token":"%s","password":"staff-pass-2026"}
                                """.formatted(emails.lastToken())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.accessToken");
    }

    /** A patient: an account with no clinic membership (ADR-012). */
    protected record TestPatient(long id, String token) {
    }

    private int patientCounter = 0;

    /** Registers a new patient through the real API; returns its id and account token. */
    protected TestPatient newPatient() throws Exception {
        patientCounter++;
        String email = "patient" + patientCounter + "@clinicq.test";
        String response = mockMvc.perform(post(API + "/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Patient","lastName":"Test","email":"%s",
                                 "phone":"+91970000%04d","password":"patient-pass-2026"}
                                """.formatted(email, patientCounter)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
        return new TestPatient(id, JsonPath.read(response, "$.data.accessToken"));
    }

    /** From now on, every request in this test sends this token, unless it sets its own Authorization header. */
    protected void actAs(String token) {
        mockMvc = buildMockMvc(token);
    }

    protected void actAsAdminOf(long clinicId) {
        actAs(adminToken(clinicId));
    }

    /** Back to requests without a token (a patient who isn't logged in). */
    protected void actAsAnonymous() {
        mockMvc = buildMockMvc(null);
    }

    /** The Authorization header value for a token. */
    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    private MockMvc buildMockMvc(String token) {
        DefaultMockMvcBuilder builder = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity());
        if (token != null) {
            // Merged into every request; a request's own Authorization header wins
            builder.defaultRequest(get("/").header(HttpHeaders.AUTHORIZATION, bearer(token)));
        }
        return builder.build();
    }
}
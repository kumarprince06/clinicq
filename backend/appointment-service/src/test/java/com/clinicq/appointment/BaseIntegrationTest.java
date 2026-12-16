package com.clinicq.appointment;

import com.clinicq.appointment.common.email.TestEmailConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base for all integration tests: the full app + real PostgreSQL (Testcontainers).
 * Every subclass shares ONE Spring context and ONE container (same config → cached context).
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

    @BeforeEach
    void setUp() {
        // MockMvc on the real app: same controllers, /api/v1 prefix, validation and exception handler
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // Each test starts with empty tables and ids from 1; flyway_schema_history is kept
        jdbcTemplate.execute(
                "TRUNCATE TABLE slots, leaves, schedules, doctors, users, clinics RESTART IDENTITY CASCADE");
    }

    // ---------- helpers: create data through the real API, return the new id ----------

    private int signupCounter = 0;

    /** Signs up a clinic in Bengaluru with the given name and timezone; returns the clinic id. */
    protected long createClinic(String name, String timezone) throws Exception {
        return signupClinic("""
                {"name":"%s","area":"Indiranagar","city":"Bengaluru","timezone":"%s"}
                """.formatted(name, timezone));
    }

    /** Signs up a clinic from the given "clinic" JSON object, with a fresh admin; returns the clinic id. */
    protected long signupClinic(String clinicJson) throws Exception {
        String response = mockMvc.perform(post(API + "/clinics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody(clinicJson)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.data.clinic.id")).longValue();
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

    protected long createDoctor(long clinicId, String lastName, String specialty) throws Exception {
        String body = """
                {"firstName":"Test","lastName":"%s","specialty":"%s"}
                """.formatted(lastName, specialty);
        return postAndReturnId(API + "/clinics/" + clinicId + "/doctors", body);
    }

    protected long postAndReturnId(String url, String json) throws Exception {
        String response = mockMvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.data.id")).longValue();
    }
}
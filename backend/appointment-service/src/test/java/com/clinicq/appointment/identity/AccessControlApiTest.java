package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.identity.enums.Role;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDate;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The access rules of ADR-012: tokens, permissions per role, and the clinic in the URL. */
class AccessControlApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long doctorId;

    @BeforeEach
    void createClinicAndDoctor() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
    }

    @Test
    void noToken_onProtectedEndpoint_returns401Json() throws Exception {
        mockMvc.perform(get(staffUrl()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Please log in to continue.")));
    }

    @Test
    void accountToken_withoutAClinic_returns403() throws Exception {
        actAs(registerAndGetToken("patient@clinicq.test"));     // logged in, but not staff here

        mockMvc.perform(get(staffUrl()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", is("You do not have permission to do this.")));
    }

    @Test
    void receptionist_canAddALeave_butNotChangeTheSchedule() throws Exception {
        actAs(staffToken(clinicId, Role.RECEPTIONIST));

        LocalDate day = LocalDate.now().plusDays(2);
        mockMvc.perform(post(doctorUrl() + "/leaves")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromDate\":\"%s\",\"toDate\":\"%s\"}".formatted(day, day)))
                .andExpect(status().isCreated());                     // LEAVE_CREATE: yes

        mockMvc.perform(put(doctorUrl() + "/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocks\":[]}"))
                .andExpect(status().isForbidden());                   // SCHEDULE_UPDATE: no
    }

    @Test
    void receptionist_cannotAddStaff_evenThoughTheyCanSeeIt() throws Exception {
        actAs(staffToken(clinicId, Role.RECEPTIONIST));

        mockMvc.perform(get(staffUrl())).andExpect(status().isOk());  // STAFF_READ: yes
        mockMvc.perform(post(staffUrl())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"New","lastName":"Admin","email":"new@clinicq.test",
                                 "phone":"+919811111111","role":"CLINIC_ADMIN"}
                                """))
                .andExpect(status().isForbidden());                   // STAFF_CREATE: admin only
    }

    @Test
    void inactiveDoctors_needDoctorRead() throws Exception {
        String inactive = API + "/clinics/" + clinicId + "/doctors?active=false";

        mockMvc.perform(get(inactive)).andExpect(status().isForbidden());          // anonymous

        actAs(staffToken(clinicId, Role.RECEPTIONIST));                            // has DOCTOR_READ
        mockMvc.perform(get(inactive)).andExpect(status().isOk());
    }

    @Test
    void admin_canUpdateTheirOwnClinic() throws Exception {
        actAsAdminOf(clinicId);

        // Guards against renaming {clinicId} in a controller: that would quietly lock everyone out
        mockMvc.perform(put(API + "/clinics/{id}", clinicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sharma Care","area":"Koramangala","city":"Bengaluru"}
                                """))
                .andExpect(status().isOk());
    }

    // ---------- helpers ----------

    private String staffUrl() {
        return API + "/clinics/" + clinicId + "/staff";
    }

    private String doctorUrl() {
        return API + "/clinics/" + clinicId + "/doctors/" + doctorId;
    }

    private String registerAndGetToken(String email) throws Exception {
        String response = mockMvc.perform(post(API + "/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Pat","lastName":"Ient","email":"%s",
                                 "phone":"+919833333333","password":"patient-pass-2026"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.data.accessToken");
    }
}
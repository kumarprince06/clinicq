package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.identity.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Viewing and replacing what DOCTOR and RECEPTIONIST may do (ADR-012). */
class RolePermissionApiTest extends BaseIntegrationTest {

    private static final String RECEPTIONIST = "$.data.roles[?(@.role=='RECEPTIONIST')]";

    private long clinicId;

    @BeforeEach
    void createClinicAndActAsAdmin() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(clinicId);
    }

    @Test
    void get_showsEachRole_adminHasEverything_andAdminOnlyPermissionsAreMarked() throws Exception {
        mockMvc.perform(get(url()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[*].role", contains("DOCTOR", "RECEPTIONIST", "CLINIC_ADMIN")))
                .andExpect(jsonPath("$.data.roles[?(@.role=='CLINIC_ADMIN')].editable", contains(false)))
                .andExpect(jsonPath("$.data.roles[?(@.role=='CLINIC_ADMIN')].permissions[*]", hasItem("STAFF_CREATE")))
                .andExpect(jsonPath(RECEPTIONIST + ".permissions[*]", hasItem("LEAVE_CREATE")))      // a default
                .andExpect(jsonPath(RECEPTIONIST + ".permissions[*]", not(hasItem("SCHEDULE_UPDATE"))))
                .andExpect(jsonPath("$.data.available[?(@.permission=='STAFF_CREATE')].grantable", contains(false)))
                .andExpect(jsonPath("$.data.available[?(@.permission=='DOCTOR_READ')].grantable", contains(true)));
    }

    @Test
    void put_replacesTheWholeSet() throws Exception {
        replace("RECEPTIONIST", "[\"SCHEDULE_UPDATE\", \"DOCTOR_READ\"]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role", is("RECEPTIONIST")))
                .andExpect(jsonPath("$.data.permissions", contains("DOCTOR_READ", "SCHEDULE_UPDATE")));  // enum order

        mockMvc.perform(get(url()))
                .andExpect(jsonPath(RECEPTIONIST + ".permissions[*]", hasSize(2)));    // the old defaults are gone
    }

    @Test
    void newPermissions_applyToTheNextToken() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");
        replace("RECEPTIONIST", "[\"SCHEDULE_UPDATE\"]").andExpect(status().isOk());

        actAs(staffToken(clinicId, Role.RECEPTIONIST));        // a token issued after the change
        mockMvc.perform(put(API + "/clinics/{c}/doctors/{d}/schedule", clinicId, doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"blocks\":[]}"))
                .andExpect(status().isOk());
    }

    @Test
    void put_emptyList_removesEverything() throws Exception {
        replace("RECEPTIONIST", "[]").andExpect(status().isOk());

        actAs(staffToken(clinicId, Role.RECEPTIONIST));
        mockMvc.perform(get(API + "/clinics/{c}/staff", clinicId))
                .andExpect(status().isForbidden());              // STAFF_READ was a default; now gone
    }

    @Test
    void receptionist_canRead_butCannotChange() throws Exception {
        actAs(staffToken(clinicId, Role.RECEPTIONIST));         // has PERMISSION_READ, not PERMISSION_UPDATE

        mockMvc.perform(get(url())).andExpect(status().isOk());
        replace("RECEPTIONIST", "[\"SCHEDULE_UPDATE\"]").andExpect(status().isForbidden());
    }

    @Test
    void put_clinicAdmin_returns422() throws Exception {
        replace("CLINIC_ADMIN", "[\"DOCTOR_READ\"]")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("CLINIC_ADMIN always has every permission and can't be edited.")));
    }

    @Test
    void put_adminOnlyPermission_returns422_andChangesNothing() throws Exception {
        replace("RECEPTIONIST", "[\"DOCTOR_READ\", \"STAFF_CREATE\"]")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", containsString("STAFF_CREATE")));

        mockMvc.perform(get(url()))
                .andExpect(jsonPath(RECEPTIONIST + ".permissions[*]", hasItem("LEAVE_CREATE")));   // defaults kept
    }

    @Test
    void put_unknownPermissionOrRole_returns400() throws Exception {
        replace("RECEPTIONIST", "[\"FLY_A_PLANE\"]").andExpect(status().isBadRequest());
        replace("NURSE", "[\"DOCTOR_READ\"]").andExpect(status().isBadRequest());
    }

    @Test
    void put_withoutPermissions_returns400() throws Exception {
        mockMvc.perform(put(url() + "/RECEPTIONIST")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherClinicsPermissions_return403() throws Exception {
        long otherClinic = createClinic("City Care", "Asia/Kolkata");

        mockMvc.perform(get(API + "/clinics/{id}/role-permissions", otherClinic))
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private String url() {
        return API + "/clinics/" + clinicId + "/role-permissions";
    }

    private ResultActions replace(String role, String permissionsJson) throws Exception {
        return mockMvc.perform(put(url() + "/" + role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"permissions\":" + permissionsJson + "}"));
    }
}
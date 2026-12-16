package com.clinicq.appointment.identity;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StaffApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long adminId;

    @BeforeEach
    void createClinicWithAdmin() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        adminId = userId("admin1@clinicq.test");
        actAsAdminOf(clinicId);
    }

    // ====================================== List =======================================

    @Test
    void list_returnsStaffSortedByLastName_withRoleAndStatus() throws Exception {
        addMembership(register("zoya@gmail.com", "Zoya", "Khan"), clinicId, "DOCTOR");
        addMembership(register("arjun@gmail.com", "Arjun", "Mehta"), clinicId, "RECEPTIONIST");
        addMembership(invited("bala@gmail.com", "Bala", "Rao"), clinicId, "DOCTOR");

        mockMvc.perform(get(staffUrl()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(4)))
                .andExpect(jsonPath("$.data[*].lastName", contains("Khan", "Mehta", "Rao", "Test")))
                .andExpect(jsonPath("$.data[*].role", contains("DOCTOR", "RECEPTIONIST", "DOCTOR", "CLINIC_ADMIN")))
                .andExpect(jsonPath("$.data[*].status", contains("ACTIVE", "ACTIVE", "INVITED", "ACTIVE")))
                .andExpect(jsonPath("$.data[3].userId", is((int) adminId)));     // the user's id, not the membership's
    }

    @Test
    void list_onlyShowsThisClinicsStaff() throws Exception {
        long otherClinic = createClinic("Other Clinic", "Asia/Kolkata");     // brings its own admin

        mockMvc.perform(get(staffUrl()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].email", is("admin1@clinicq.test")));

        actAsAdminOf(otherClinic);
        mockMvc.perform(get(API + "/clinics/" + otherClinic + "/staff"))
                .andExpect(jsonPath("$.data[0].email", is("admin2@clinicq.test")));
    }

    @Test
    void list_ofMissingClinic_returns404() throws Exception {
        mockMvc.perform(get(API + "/clinics/999/staff"))
                .andExpect(status().isNotFound());
    }

    @Test
    void list_ofAnotherClinic_returns403() throws Exception {
        mockMvc.perform(get(API + "/clinics/999/staff"))
                .andExpect(status().isForbidden());
    }

    // ==================================== Change role ====================================

    @Test
    void changeRole_updatesTheRole() throws Exception {
        long doctor = register("zoya@gmail.com", "Zoya", "Khan");
        addMembership(doctor, clinicId, "DOCTOR");

        changeRole(doctor, "RECEPTIONIST")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId", is((int) doctor)))
                .andExpect(jsonPath("$.data.role", is("RECEPTIONIST")));

        assertThat(roleOf(doctor)).isEqualTo("RECEPTIONIST");
    }

    @Test
    void changeRole_toTheSameRole_returns200Unchanged() throws Exception {
        changeRole(adminId, "CLINIC_ADMIN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role", is("CLINIC_ADMIN")));
    }

    @Test
    void changeRole_demotingTheLastAdmin_returns422_andKeepsTheRole() throws Exception {
        changeRole(adminId, "DOCTOR")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("A clinic must keep at least one admin.")));

        assertThat(roleOf(adminId)).isEqualTo("CLINIC_ADMIN");
    }

    @Test
    void changeRole_demotingAnAdmin_isAllowed_whenAnotherAdminExists() throws Exception {
        long second = register("priya@gmail.com", "Priya", "Sharma");
        addMembership(second, clinicId, "DOCTOR");
        changeRole(second, "CLINIC_ADMIN").andExpect(status().isOk());      // promote

        changeRole(adminId, "DOCTOR").andExpect(status().isOk());           // now the first can step down

        assertThat(roleOf(adminId)).isEqualTo("DOCTOR");
    }

    @Test
    void changeRole_withUnknownRole_returns400() throws Exception {
        mockMvc.perform(put(staffUrl() + "/" + adminId + "/role")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"NURSE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changeRole_withoutRole_returns400() throws Exception {
        mockMvc.perform(put(staffUrl() + "/" + adminId + "/role")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("role")));
    }

    @Test
    void changeRole_ofSomeoneNotOnThisClinicsStaff_returns404() throws Exception {
        long outsider = register("zoya@gmail.com", "Zoya", "Khan");      // has an account, no membership here

        changeRole(outsider, "DOCTOR").andExpect(status().isNotFound());
    }

    // ====================================== Remove =======================================

    @Test
    void remove_endsTheMembership_butKeepsTheAccount() throws Exception {
        long doctor = register("zoya@gmail.com", "Zoya", "Khan");
        addMembership(doctor, clinicId, "DOCTOR");

        mockMvc.perform(delete(staffUrl() + "/" + doctor))
                .andExpect(status().isNoContent());

        assertThat(count("select count(*) from clinic_memberships where user_id = " + doctor)).isZero();
        assertThat(count("select count(*) from users where id = " + doctor)).isEqualTo(1);
    }

    @Test
    void remove_theLastAdmin_returns422_andKeepsThem() throws Exception {
        mockMvc.perform(delete(staffUrl() + "/" + adminId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("A clinic must keep at least one admin.")));

        assertThat(roleOf(adminId)).isEqualTo("CLINIC_ADMIN");
    }

    @Test
    void remove_oneOfTwoAdmins_isAllowed() throws Exception {
        long second = register("priya@gmail.com", "Priya", "Sharma");
        addMembership(second, clinicId, "CLINIC_ADMIN");

        mockMvc.perform(delete(staffUrl() + "/" + adminId))
                .andExpect(status().isNoContent());
    }

    @Test
    void remove_twice_returns404TheSecondTime() throws Exception {
        long doctor = register("zoya@gmail.com", "Zoya", "Khan");
        addMembership(doctor, clinicId, "DOCTOR");

        mockMvc.perform(delete(staffUrl() + "/" + doctor)).andExpect(status().isNoContent());
        mockMvc.perform(delete(staffUrl() + "/" + doctor)).andExpect(status().isNotFound());
    }

    // ====================================== Helpers =======================================

    private String staffUrl() {
        return API + "/clinics/" + clinicId + "/staff";
    }

    private org.springframework.test.web.servlet.ResultActions changeRole(long userId, String role) throws Exception {
        return mockMvc.perform(put(staffUrl() + "/" + userId + "/role")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"" + role + "\"}"));
    }

    /** A person with a password, created through the real register endpoint. Returns their user id. */
    private long register(String email, String firstName, String lastName) throws Exception {
        mockMvc.perform(post(API + "/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"%s","lastName":"%s","email":"%s",
                         "phone":"+919876543210","password":"clinic-pass-2026"}
                        """.formatted(firstName, lastName, email)))
                .andExpect(status().isCreated());
        return userId(email);
    }

    /** A person invited but without a password yet (what an invitation will create). */
    private long invited(String email, String firstName, String lastName) {
        jdbcTemplate.update("insert into users (first_name, last_name, email, phone) values (?, ?, ?, '+919800000999')",
                firstName, lastName, email);
        return userId(email);
    }

    private void addMembership(long userId, long clinicId, String role) {
        jdbcTemplate.update("insert into clinic_memberships (user_id, clinic_id, role) values (?, ?, ?)",
                userId, clinicId, role);
    }

    private long userId(String email) {
        return jdbcTemplate.queryForObject("select id from users where email = ?", Long.class, email);
    }

    private String roleOf(long userId) {
        return jdbcTemplate.queryForObject(
                "select role from clinic_memberships where user_id = ? and clinic_id = ?", String.class, userId, clinicId);
    }

    private int count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
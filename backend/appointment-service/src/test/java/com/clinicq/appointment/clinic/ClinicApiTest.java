package com.clinicq.appointment.clinic;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.identity.enums.DefaultPermissions;
import com.clinicq.appointment.identity.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


public class ClinicApiTest extends BaseIntegrationTest {

    private static final String CLINICS = API + "/clinics";

    // ====================================== Signup (POST /clinics) =======================================

    @Test
    void signup_returns201_withClinicDefaults_andTheAdminLoggedIn() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru"}
                        """)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.clinic.id", is(1)))
                .andExpect(jsonPath("$.data.clinic.name", is("Sharma Clinic")))
                .andExpect(jsonPath("$.data.clinic.timezone", is("UTC")))
                .andExpect(jsonPath("$.data.clinic.releaseTime", is("08:00:00")))
                .andExpect(jsonPath("$.data.clinic.bookingWindowDays", is(7)))
                .andExpect(jsonPath("$.data.auth.accessToken", notNullValue()))
                .andExpect(jsonPath("$.data.auth.clinicId", is(1)))
                .andExpect(jsonPath("$.data.auth.role", is("CLINIC_ADMIN")))
                .andExpect(jsonPath("$.data.auth.memberships", hasSize(1)))
                .andExpect(jsonPath("$.data.auth.memberships[0].clinicName", is("Sharma Clinic")));
    }

    @Test
    void signup_savesTheAdminMembership_andDefaultPermissionsForDoctorAndReceptionist() throws Exception {
        long clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");

        assertThat(count("select count(*) from users")).isEqualTo(1);
        assertThat(count("select count(*) from clinic_memberships where clinic_id = " + clinicId
                + " and role = 'CLINIC_ADMIN'")).isEqualTo(1);
        assertThat(count("select count(*) from clinic_role_permissions where clinic_id = " + clinicId
                + " and role = 'DOCTOR'")).isEqualTo(DefaultPermissions.forRole(Role.DOCTOR).size());
        assertThat(count("select count(*) from clinic_role_permissions where clinic_id = " + clinicId
                + " and role = 'RECEPTIONIST'")).isEqualTo(DefaultPermissions.forRole(Role.RECEPTIONIST).size());
        assertThat(count("select count(*) from clinic_role_permissions where role = 'CLINIC_ADMIN'")).isZero();
    }

    @Test
    void signup_withPartialPolicy_keepsOtherDefaults() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru","timezone":"Asia/Kolkata"}
                        """)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.clinic.timezone", is("Asia/Kolkata")))
                .andExpect(jsonPath("$.data.clinic.releaseTime", is("08:00:00")))
                .andExpect(jsonPath("$.data.clinic.bookingWindowDays", is(7)));
    }

    @Test
    void signup_withoutClinicName_returns400_withTheNestedFieldPath() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"area":"Indiranagar","city":"Bengaluru"}
                        """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].field", is("clinic.name")));
    }

    @Test
    void signup_withNameTooLong_returns400() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"name":"%s","area":"Indiranagar","city":"Bengaluru"}
                        """.formatted("a".repeat(121)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("clinic.name")));
    }

    @Test
    void signup_withBookingWindowOutOfRange_returns400() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru","bookingWindowDays":61}
                        """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("clinic.bookingWindowDays")));
    }

    @Test
    void signup_withoutAdmin_returns400() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"clinic": {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru"}}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("admin")));
    }

    @Test
    void signup_withShortAdminPassword_returns400() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"clinic": {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru"},
                         "admin":  {"firstName":"Priya","lastName":"Sharma","email":"priya@gmail.com",
                                    "phone":"+919876543210","password":"short1"}}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("admin.password")));
    }

    @Test
    void signup_withInvalidTimezone_returns422_andSavesNothing() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content(signupBody("""
                        {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru","timezone":"Asia/Kolkatta"}
                        """)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("Invalid timezone: Asia/Kolkatta")));

        // The admin was inserted BEFORE the clinic failed: the rollback must have removed them too
        assertThat(count("select count(*) from users")).isZero();
        assertThat(count("select count(*) from clinics")).isZero();
    }

    @Test
    void signup_withAnAdminEmailThatAlreadyHasAnAccount_returns422_andCreatesNoClinic() throws Exception {
        mockMvc.perform(post(API + "/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName":"Priya","lastName":"Sharma","email":"priya@gmail.com",
                         "phone":"+919876543210","password":"clinic-pass-2026"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"clinic": {"name":"Sharma Clinic","area":"Indiranagar","city":"Bengaluru"},
                         "admin":  {"firstName":"Priya","lastName":"Sharma","email":"PRIYA@gmail.com",
                                    "phone":"+919876543210","password":"clinic-pass-2026"}}
                        """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("An account with this email already exists.")));

        assertThat(count("select count(*) from clinics")).isZero();
    }

    @Test
    void signup_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post(CLINICS).contentType(MediaType.APPLICATION_JSON).content("{\"clinic\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed request body")));
    }

    // ====================================== get =======================================

    @Test
    void getClinic_returns200() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");

        mockMvc.perform(get(CLINICS + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is((int) id)))
                .andExpect(jsonPath("$.data.name", is("Sharma Clinic")))
                .andExpect(jsonPath("$.data.timezone", is("Asia/Kolkata")));
    }

    @Test
    void getMissingClinic_returns404() throws Exception {
        mockMvc.perform(get(CLINICS + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Clinic 999 not found")));
    }

    @Test
    void getClinic_withNonNumericId_returns400() throws Exception {
        mockMvc.perform(get(CLINICS + "/abc"))
                .andExpect(status().isBadRequest());
    }

    // ===================================== search =====================================

    @Test
    void search_byCity_returnsOnlyThatCity() throws Exception {
        createClinic("A Clinic", "Indiranagar", "Bengaluru");
        createClinic("B Clinic", "Koramangala", "Bengaluru");
        createClinic("C Clinic", "Kothrud", "Pune");

        mockMvc.perform(get(CLINICS).param("city", "Bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(2)))
                .andExpect(jsonPath("$.data.content", hasSize(2)));
    }

    @Test
    void search_byCity_isCaseInsensitive() throws Exception {
        createClinic("A Clinic", "Indiranagar", "Bengaluru");

        mockMvc.perform(get(CLINICS).param("city", "bengaluru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)));
    }

    @Test
    void search_byCityAndArea_filtersBoth() throws Exception {
        createClinic("A Clinic", "Indiranagar", "Bengaluru");
        createClinic("B Clinic", "Koramangala", "Bengaluru");

        mockMvc.perform(get(CLINICS).param("city", "Bengaluru").param("area", "Indiranagar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].name", is("A Clinic")));
    }

    @Test
    void search_byAreaOnly_ignoresArea() throws Exception {
        // Area names repeat across cities, so area is only applied together with a city
        createClinic("A Clinic", "Indiranagar", "Bengaluru");
        createClinic("B Clinic", "Koramangala", "Bengaluru");
        createClinic("C Clinic", "Kothrud", "Pune");

        mockMvc.perform(get(CLINICS).param("area", "Indiranagar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(3)));
    }

    @Test
    void search_isSortedByNameByDefault() throws Exception {
        createClinic("Zed Clinic", "Indiranagar", "Bengaluru");
        createClinic("Alpha Clinic", "Indiranagar", "Bengaluru");

        mockMvc.perform(get(CLINICS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name", is("Alpha Clinic")))
                .andExpect(jsonPath("$.data.content[1].name", is("Zed Clinic")));
    }

    @Test
    void search_withPageSize_returnsOnePage() throws Exception {
        createClinic("A Clinic", "Indiranagar", "Bengaluru");
        createClinic("B Clinic", "Indiranagar", "Bengaluru");
        createClinic("C Clinic", "Indiranagar", "Bengaluru");

        mockMvc.perform(get(CLINICS).param("size", "2").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(2)))
                .andExpect(jsonPath("$.data.totalElements", is(3)))
                .andExpect(jsonPath("$.data.totalPages", is(2)));
    }

    @Test
    void search_withBadSortField_returns400() throws Exception {
        mockMvc.perform(get(CLINICS).param("sort", "nope"))
                .andExpect(status().isBadRequest());
    }

    // ================================ update details ==================================

    @Test
    void updateDetails_changesNameAreaCity() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sharma Care","area":"Koramangala","city":"Bengaluru"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name", is("Sharma Care")));

        // A second request proves the change was committed (dirty checking), not just returned
        mockMvc.perform(get(CLINICS + "/" + id))
                .andExpect(jsonPath("$.data.name", is("Sharma Care")))
                .andExpect(jsonPath("$.data.area", is("Koramangala")));
    }

    @Test
    void updateDetails_missingClinic_returns404() throws Exception {
        mockMvc.perform(put(CLINICS + "/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sharma Care","area":"Koramangala","city":"Bengaluru"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateDetails_ofAnotherClinic_returns403() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sharma Care","area":"Koramangala","city":"Bengaluru"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateDetails_withBlankCity_returns400() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Sharma Care","area":"Koramangala","city":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("city")));
    }

    // ============================= update booking policy ==============================

    @Test
    void updateBookingPolicy_changesValues() throws Exception {
        long id = createClinic("Sharma Clinic", "UTC");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/" + id + "/booking-policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timezone":"Asia/Kolkata","releaseTime":"12:30","bookingWindowDays":14}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.timezone", is("Asia/Kolkata")));

        mockMvc.perform(get(CLINICS + "/" + id))
                .andExpect(jsonPath("$.data.timezone", is("Asia/Kolkata")))
                .andExpect(jsonPath("$.data.releaseTime", is("12:30:00")))
                .andExpect(jsonPath("$.data.bookingWindowDays", is(14)));
    }

    @Test
    void updateBookingPolicy_withInvalidTimezone_returns422AndKeepsOldPolicy() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/" + id + "/booking-policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timezone":"Mars/Olympus","releaseTime":"12:30","bookingWindowDays":14}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message", is("Invalid timezone: Mars/Olympus")));

        mockMvc.perform(get(CLINICS + "/" + id))
                .andExpect(jsonPath("$.data.timezone", is("Asia/Kolkata")))
                .andExpect(jsonPath("$.data.bookingWindowDays", is(7)));
    }

    @Test
    void updateBookingPolicy_withMissingReleaseTime_returns400() throws Exception {
        long id = createClinic("Sharma Clinic", "Asia/Kolkata");
        actAsAdminOf(id);

        mockMvc.perform(put(CLINICS + "/" + id + "/booking-policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timezone":"Asia/Kolkata","bookingWindowDays":14}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("releaseTime")));
    }

    @Test
    void updateBookingPolicy_missingClinic_returns404() throws Exception {

        mockMvc.perform(put(CLINICS + "/999/booking-policy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"timezone":"Asia/Kolkata","releaseTime":"12:30","bookingWindowDays":14}
                                """))
                .andExpect(status().isNotFound());
    }

    // ===================================== helpers ====================================

    private long createClinic(String name, String area, String city) throws Exception {
        return signupClinic("""
                {"name":"%s","area":"%s","city":"%s"}
                """.formatted(name, area, city));
    }

    private int count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }


}

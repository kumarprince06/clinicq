package com.clinicq.appointment.doctor;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class DoctorApiTest extends BaseIntegrationTest {

    private long clinicId;
    private long otherClinicId;

    // Runs after the base class's setUp (which cleans the DB), so every test gets two fresh clinics
    @BeforeEach
    void createClinics() throws Exception {
        clinicId = createClinic("Sharma Clinic", "Asia/Kolkata");
        otherClinicId = createClinic("City Care", "Asia/Kolkata");
        actAsAdminOf(clinicId);
    }

    private String doctors(long clinic) {
        return API + "/clinics/" + clinic + "/doctors";
    }

    // ===================================== create =====================================

    @Test
    void createDoctor_returns201WithDefaults() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message", is("Doctor added")))
                .andExpect(jsonPath("$.data.clinicId", is((int) clinicId)))
                .andExpect(jsonPath("$.data.specialty", is("CARDIOLOGY")))
                .andExpect(jsonPath("$.data.specialtyName", is("Cardiology")))
                .andExpect(jsonPath("$.data.defaultConsultMinutes", is(10)))
                .andExpect(jsonPath("$.data.active", is(true)));
    }

    @Test
    void createDoctor_withConsultMinutes_usesThem() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY",
                                 "defaultConsultMinutes":20}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.defaultConsultMinutes", is(20)));
    }

    @Test
    void createDoctor_inMissingClinic_returns404() throws Exception {
        mockMvc.perform(post(doctors(999))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Clinic 999 not found")));
    }

    @Test
    void createDoctor_withoutSpecialty_returns400() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("specialty")));
    }

    @Test
    void createDoctor_withUnknownSpecialty_returns400() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"WIZARDRY"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Malformed request body")));
    }

    @Test
    void createDoctor_withConsultMinutesOutOfRange_returns400() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY",
                                 "defaultConsultMinutes":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("defaultConsultMinutes")));
    }

    @Test
    void createDoctor_withLastNameTooLong_returns400() throws Exception {
        mockMvc.perform(post(doctors(clinicId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"%s","specialty":"CARDIOLOGY"}
                                """.formatted("a".repeat(61))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("lastName")));
    }

    @Test
    void createDoctor_inAnotherClinic_returns403() throws Exception {
        mockMvc.perform(post(doctors(999))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY"}
                                """))
                .andExpect(status().isForbidden());
    }

    // ====================================== get =======================================

    @Test
    void getDoctor_returns200() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        mockMvc.perform(get(doctors(clinicId) + "/" + doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id", is((int) doctorId)))
                .andExpect(jsonPath("$.data.lastName", is("Rao")));
    }

    @Test
    void getMissingDoctor_returns404() throws Exception {
        mockMvc.perform(get(doctors(clinicId) + "/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Doctor 999 not found")));
    }

    @Test
    void getDoctor_inMissingClinic_returns404ForClinic() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        mockMvc.perform(get(doctors(999) + "/" + doctorId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Clinic 999 not found")));
    }

    // =============================== tenant isolation =================================

    @Test
    void getDoctor_fromAnotherClinic_returns404() throws Exception {
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");

        // Clinic 1's URL, clinic 2's doctor: must look like it doesn't exist
        mockMvc.perform(get(doctors(clinicId) + "/" + otherDoctorId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Doctor " + otherDoctorId + " not found")));
    }

    @Test
    void updateDoctor_fromAnotherClinic_returns404AndLeavesItUnchanged() throws Exception {
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");

        mockMvc.perform(put(doctors(clinicId) + "/" + otherDoctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Hacked","lastName":"Hacked","specialty":"CARDIOLOGY",
                                 "defaultConsultMinutes":5}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(doctors(otherClinicId) + "/" + otherDoctorId))
                .andExpect(jsonPath("$.data.lastName", is("Khan")))
                .andExpect(jsonPath("$.data.specialty", is("DERMATOLOGY")));
    }

    @Test
    void deactivateDoctor_fromAnotherClinic_returns404AndLeavesItActive() throws Exception {
        long otherDoctorId = createDoctor(otherClinicId, "Khan", "DERMATOLOGY");

        mockMvc.perform(post(doctors(clinicId) + "/" + otherDoctorId + "/deactivate"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(doctors(otherClinicId) + "/" + otherDoctorId))
                .andExpect(jsonPath("$.data.active", is(true)));
    }

    @Test
    void listDoctors_onlyShowsOwnClinic() throws Exception {
        createDoctor(clinicId, "Rao", "CARDIOLOGY");
        createDoctor(otherClinicId, "Khan", "DERMATOLOGY");

        mockMvc.perform(get(doctors(clinicId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].lastName", is("Rao")));
    }

    // ====================================== list ======================================

    @Test
    void listDoctors_activeOnlyByDefault_sortedByLastName() throws Exception {
        createDoctor(clinicId, "Rao", "CARDIOLOGY");
        createDoctor(clinicId, "Iyer", "DERMATOLOGY");
        long mehtaId = createDoctor(clinicId, "Mehta", "CARDIOLOGY");
        mockMvc.perform(post(doctors(clinicId) + "/" + mehtaId + "/deactivate"))
                .andExpect(status().isOk());

        mockMvc.perform(get(doctors(clinicId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(2)))
                .andExpect(jsonPath("$.data.content[0].lastName", is("Iyer")))
                .andExpect(jsonPath("$.data.content[1].lastName", is("Rao")));
    }

    @Test
    void listDoctors_activeFalse_showsOnlyInactive() throws Exception {
        createDoctor(clinicId, "Rao", "CARDIOLOGY");
        long mehtaId = createDoctor(clinicId, "Mehta", "CARDIOLOGY");
        mockMvc.perform(post(doctors(clinicId) + "/" + mehtaId + "/deactivate"))
                .andExpect(status().isOk());

        mockMvc.perform(get(doctors(clinicId)).param("active", "false"))
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].lastName", is("Mehta")));
    }

    @Test
    void listDoctors_bySpecialty_filters() throws Exception {
        createDoctor(clinicId, "Rao", "CARDIOLOGY");
        createDoctor(clinicId, "Iyer", "DERMATOLOGY");

        mockMvc.perform(get(doctors(clinicId)).param("specialty", "DERMATOLOGY"))
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].lastName", is("Iyer")));
    }

    @Test
    void listDoctors_withUnknownSpecialty_returns400() throws Exception {
        mockMvc.perform(get(doctors(clinicId)).param("specialty", "WIZARDRY"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Invalid value for parameter 'specialty'")));
    }

    @Test
    void listDoctors_inMissingClinic_returns404() throws Exception {
        mockMvc.perform(get(doctors(999)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", is("Clinic 999 not found")));
    }

    // ===================================== update =====================================

    @Test
    void updateDoctor_changesAllFields() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        mockMvc.perform(put(doctors(clinicId) + "/" + doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao-Menon","specialty":"DERMATOLOGY",
                                 "defaultConsultMinutes":15}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Doctor updated")));

        // Second request proves the change was committed
        mockMvc.perform(get(doctors(clinicId) + "/" + doctorId))
                .andExpect(jsonPath("$.data.lastName", is("Rao-Menon")))
                .andExpect(jsonPath("$.data.specialty", is("DERMATOLOGY")))
                .andExpect(jsonPath("$.data.defaultConsultMinutes", is(15)));
    }

    @Test
    void updateDoctor_withoutConsultMinutes_returns400() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        // Unlike create, update needs every field (full replace)
        mockMvc.perform(put(doctors(clinicId) + "/" + doctorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Asha","lastName":"Rao","specialty":"CARDIOLOGY"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("defaultConsultMinutes")));
    }

    // ============================= activate / deactivate ==============================

    @Test
    void deactivateThenActivate_togglesActive() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        mockMvc.perform(post(doctors(clinicId) + "/" + doctorId + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Doctor deactivated")))
                .andExpect(jsonPath("$.data.active", is(false)));

        mockMvc.perform(post(doctors(clinicId) + "/" + doctorId + "/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Doctor activated")))
                .andExpect(jsonPath("$.data.active", is(true)));
    }

    @Test
    void deactivate_isIdempotent() throws Exception {
        long doctorId = createDoctor(clinicId, "Rao", "CARDIOLOGY");

        mockMvc.perform(post(doctors(clinicId) + "/" + doctorId + "/deactivate"))
                .andExpect(status().isOk());
        mockMvc.perform(post(doctors(clinicId) + "/" + doctorId + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active", is(false)));
    }
}

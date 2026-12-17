package com.clinicq.appointment.doctor;

import com.clinicq.appointment.BaseIntegrationTest;
import com.clinicq.appointment.doctor.enums.Specialty;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SpecialtyApiTest extends BaseIntegrationTest {

    @Test
    void listsEverySpecialtyWithoutLogin() throws Exception {
        actAsAnonymous();

        mockMvc.perform(get(API + "/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(Specialty.values().length)))
                .andExpect(jsonPath("$.data[0].code", is("GENERAL_PHYSICIAN")))
                .andExpect(jsonPath("$.data[0].name", is("General Physician")));
    }
}
package com.clinicq.appointment.common;

import com.clinicq.appointment.BaseIntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpenApiDocsTest extends BaseIntegrationTest {

    @Test
    void apiDocs_listVersionedEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title", is("ClinicQ Appointment API")))
                .andExpect(jsonPath("$.paths['/api/v1/clinics']", notNullValue()))
                .andExpect(jsonPath("$.paths['/api/v1/clinics/{clinicId}/doctors/{doctorId}/leaves/{leaveId}']", notNullValue()));
    }
}
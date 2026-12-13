package com.clinicq.appointment.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI clinicQOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("ClinicQ Appointment API")
                .version("V1")
                .description("""
                        Clinics, doctors, weekly schedules and leaves.
                        Every response uses the ApiResponse envelope: success, message, data, errors, timestamp.
                        """)
                .contact(new Contact().name("Prince Kumar Sharma").url("https://github.com/kumarprince06/clinicq")));
    }
}

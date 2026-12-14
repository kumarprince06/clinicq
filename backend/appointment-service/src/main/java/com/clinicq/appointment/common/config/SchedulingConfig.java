package com.clinicq.appointment.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling               // makes Spring look for @Scheduled methods
public class SchedulingConfig {
}

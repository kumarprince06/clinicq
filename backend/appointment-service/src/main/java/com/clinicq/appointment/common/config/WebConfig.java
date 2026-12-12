package com.clinicq.appointment.common.config;

import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC settings shared by all features.
 */
@Configurable
public class WebConfig implements WebMvcConfigurer {

    /** Current API version, prefixed to every controller in this application. */
    public static final String API_PREFIX = "/api/v1";

    /**
     * Serves every controller under /api/v1, so controllers only declare their resource path
     * (e.g. "/clinics"). Limited to our own package, so library endpoints such as
     * /actuator/health and the Swagger UI keep their normal paths.
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix(API_PREFIX,
                HandlerTypePredicate.forBasePackage("com.clinicq.appointment"));
    }
}

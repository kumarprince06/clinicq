package com.clinicq.appointment.common.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The caller needs a clinic token for the clinic in the path ({clinicId}) that carries this
 * permission (ADR-012). Wrong clinic or missing permission → 403. No token → 401.
 * The method must have a parameter named clinicId.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("@clinicAccess.can(#clinicId, '{value}')")
public @interface RequiresPermission {

    Permission value();
}
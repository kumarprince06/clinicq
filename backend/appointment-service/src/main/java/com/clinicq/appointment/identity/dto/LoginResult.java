package com.clinicq.appointment.identity.dto;

/** What a login-like service call returns: the JSON body, plus the refresh token the controller puts in a cookie. */
public record LoginResult<T>(
    T body,
    String refreshToken
) {
}

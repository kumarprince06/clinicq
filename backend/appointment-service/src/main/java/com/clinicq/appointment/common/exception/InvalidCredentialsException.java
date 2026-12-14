package com.clinicq.appointment.common.exception;

import java.io.Serial;

public class InvalidCredentialsException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String DEFAULT_MESSAGE = "Invalid email or password";

    public InvalidCredentialsException() {
        super(DEFAULT_MESSAGE);
    }

    public InvalidCredentialsException(String message) {
        super(message);   // for the lockout message: "Too many failed attempts. Try again in 15 minutes."
    }
}

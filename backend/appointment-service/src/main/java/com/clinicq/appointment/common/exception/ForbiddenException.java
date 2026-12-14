package com.clinicq.appointment.common.exception;

import java.io.Serial;

/** 403: we know who the caller is, but they may not do this. (Not knowing who they are is 401.) */
public class ForbiddenException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String DEFAULT_MESSAGE = "You do not have permission to do this.";

    public ForbiddenException() {
        super(DEFAULT_MESSAGE);
    }

    public ForbiddenException(String message) {
        super(message);   // a specific reason, e.g. "You are not a member of this clinic"
    }
}

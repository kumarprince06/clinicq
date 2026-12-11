package com.clinicq.appointment.common.exception;

import java.io.Serial;

public class NotFoundException extends RuntimeException{

    @Serial
    private static final long serialVersionUID = 1L;

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " not found");
    }

}

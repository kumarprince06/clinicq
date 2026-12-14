package com.clinicq.appointment.identity.service;

import com.clinicq.appointment.common.exception.BusinessException;

import java.util.Locale;
import java.util.Set;

public final class PasswordPolicy {

    // The most-used passwords from public breach lists. Lowercase: the check ignores case.
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password", "password1", "password123", "passw0rd",
            "12345678", "123456789", "1234567890", "11111111", "00000000",
            "qwerty123", "qwertyuiop", "abcd1234", "abc12345",
            "iloveyou", "welcome1", "admin123", "letmein1",
            "sunshine", "princess", "football"
    );

    private PasswordPolicy() {
    }

    public static void checkPassword(String password) throws BusinessException {
        password = password.toLowerCase(Locale.ROOT);
        if (COMMON_PASSWORDS.contains(password)) {
            throw new BusinessException("This password is too common. Choose a less predictable one.");
        }
    }
}

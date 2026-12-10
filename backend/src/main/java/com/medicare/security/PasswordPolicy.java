package com.medicare.security;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;

public final class PasswordPolicy {

    private PasswordPolicy() {}

    public static boolean isValid(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 8 || rawPassword.length() > 128) {
            return false;
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < rawPassword.length(); i++) {
            char c = rawPassword.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        return hasLetter && hasDigit;
    }

    public static void validateOrThrow(String rawPassword) {
        if (!isValid(rawPassword)) {
            throw new ApiException(ErrorCode.WEAK_PASSWORD);
        }
    }
}

package com.medicare.security;

import com.medicare.common.exception.ApiException;
import com.medicare.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {

    @Test
    void rejectsNullShortAndWeakPasswords() {
        assertFalse(PasswordPolicy.isValid(null));
        assertFalse(PasswordPolicy.isValid("Ab12345"));
        assertFalse(PasswordPolicy.isValid("abcdefgh"));
        assertFalse(PasswordPolicy.isValid("12345678"));
        assertFalse(PasswordPolicy.isValid("a".repeat(129) + "1"));
    }

    @Test
    void acceptsCompliantPasswordsAndThrowsApiExceptionOtherwise() {
        assertTrue(PasswordPolicy.isValid("MediCare2026"));
        assertTrue(PasswordPolicy.isValid("pass1234"));
        PasswordPolicy.validateOrThrow("StrongPass99!");

        ApiException ex = assertThrows(ApiException.class, () -> PasswordPolicy.validateOrThrow("onlyletters"));
        assertEquals(ErrorCode.WEAK_PASSWORD, ex.getErrorCode());
    }
}

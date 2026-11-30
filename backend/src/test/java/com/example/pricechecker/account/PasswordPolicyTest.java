package com.example.pricechecker.account;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyTest {
    @Test
    void acceptsStrongPassword() {
        assertTrue(PasswordPolicy.isStrong("StrongPass1!"));
    }

    @Test
    void rejectsPasswordsMissingStrengthRequirements() {
        assertFalse(PasswordPolicy.isStrong("short"));
        assertFalse(PasswordPolicy.isStrong("alllowercase1!"));
        assertFalse(PasswordPolicy.isStrong("ALLUPPERCASE1!"));
        assertFalse(PasswordPolicy.isStrong("NoNumber!"));
        assertFalse(PasswordPolicy.isStrong("NoSymbol123"));
        assertFalse(PasswordPolicy.isStrong(null));
    }
}

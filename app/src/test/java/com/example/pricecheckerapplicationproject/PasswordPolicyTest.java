package com.example.pricecheckerapplicationproject;

import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class PasswordPolicyTest {
    @Test
    public void requiresAtLeastEightCharacters() {
        assertNotNull(PasswordPolicy.validationMessage("Aa1!abc"));
    }

    @Test
    public void requiresUppercaseLowercaseNumberAndSymbol() {
        assertNotNull(PasswordPolicy.validationMessage("lowercase1!"));
        assertNotNull(PasswordPolicy.validationMessage("UPPERCASE1!"));
        assertNotNull(PasswordPolicy.validationMessage("Lowercase!"));
        assertNotNull(PasswordPolicy.validationMessage("Lowercase1"));
    }

    @Test
    public void acceptsStrongPassword() {
        assertNull(PasswordPolicy.validationMessage("StrongPass1!"));
    }
}

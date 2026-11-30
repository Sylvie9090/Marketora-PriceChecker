package com.example.pricecheckerapplicationproject;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PasswordHasherTest {
    @Test
    public void verifiesOnlyThePasswordUsedToCreateTheHash() {
        char[] password = "correct horse battery".toCharArray();
        byte[] salt = PasswordHasher.newSalt();
        byte[] hash = PasswordHasher.derive(password, salt);

        assertTrue(PasswordHasher.matches(password, salt, hash));
        assertFalse(PasswordHasher.matches("incorrect password".toCharArray(), salt, hash));
    }

    @Test
    public void differentSaltsProduceDifferentHashes() {
        char[] password = "same password".toCharArray();

        assertFalse(java.util.Arrays.equals(
                PasswordHasher.derive(password, PasswordHasher.newSalt()),
                PasswordHasher.derive(password, PasswordHasher.newSalt())));
    }
}

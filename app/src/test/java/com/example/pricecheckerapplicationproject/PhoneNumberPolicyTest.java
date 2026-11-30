package com.example.pricecheckerapplicationproject;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PhoneNumberPolicyTest {
    @Test
    public void acceptsExactlyTenDigits() {
        assertTrue(PhoneNumberPolicy.isValidOptionalNumber("0781234567"));
    }

    @Test
    public void rejectsWrongLengthAndNonDigitPhoneNumbers() {
        assertFalse(PhoneNumberPolicy.isValidOptionalNumber("781234567"));
        assertFalse(PhoneNumberPolicy.isValidOptionalNumber("07812345678"));
        assertFalse(PhoneNumberPolicy.isValidOptionalNumber("07812A4567"));
        assertFalse(PhoneNumberPolicy.isValidOptionalNumber(""));
        assertFalse(PhoneNumberPolicy.isValidOptionalNumber(null));
    }
}

package com.example.pricecheckerapplicationproject;

final class PhoneNumberPolicy {
    private PhoneNumberPolicy() {
    }

    static boolean isValidOptionalNumber(String phoneNumber) {
        return phoneNumber != null && phoneNumber.matches("[0-9]{10}");
    }
}

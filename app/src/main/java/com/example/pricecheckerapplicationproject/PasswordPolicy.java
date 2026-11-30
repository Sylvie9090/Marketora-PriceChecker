package com.example.pricecheckerapplicationproject;

final class PasswordPolicy {
    private PasswordPolicy() {
    }

    static String validationMessage(String password) {
        if (password.length() < 8) return "Use at least 8 characters.";

        boolean hasLowercase = false;
        boolean hasUppercase = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;
        for (int i = 0; i < password.length(); i++) {
            char character = password.charAt(i);
            if (Character.isLowerCase(character)) hasLowercase = true;
            else if (Character.isUpperCase(character)) hasUppercase = true;
            else if (Character.isDigit(character)) hasDigit = true;
            else hasSymbol = true;
        }
        if (!hasLowercase || !hasUppercase || !hasDigit || !hasSymbol) {
            return "Use uppercase and lowercase letters, a number, and a symbol.";
        }
        return null;
    }
}

package com.example.pricecheckerapplicationproject;

public enum UserRole {
    SHOPPER("SHOPPER", "Shopper"),
    RETAILER("RETAILER", "Retailer / Reseller"),
    ADMINISTRATOR("ADMINISTRATOR", "Administrator");

    public final String storedValue;
    public final String displayName;

    UserRole(String storedValue, String displayName) {
        this.storedValue = storedValue;
        this.displayName = displayName;
    }

    public boolean canManageAccounts() {
        return this == ADMINISTRATOR;
    }

    public boolean hasRetailDashboard() {
        return this == RETAILER;
    }

    static UserRole fromStoredValue(String value) {
        for (UserRole role : values()) {
            if (role.storedValue.equals(value)) return role;
        }
        return SHOPPER;
    }
}

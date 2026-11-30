package com.example.pricecheckerapplicationproject;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UserRoleTest {
    @Test
    public void onlyAdministratorsCanManageAccounts() {
        assertTrue(UserRole.ADMINISTRATOR.canManageAccounts());
        assertFalse(UserRole.SHOPPER.canManageAccounts());
        assertFalse(UserRole.RETAILER.canManageAccounts());
    }

    @Test
    public void onlyRetailersReceiveRetailDashboard() {
        assertTrue(UserRole.RETAILER.hasRetailDashboard());
        assertFalse(UserRole.SHOPPER.hasRetailDashboard());
        assertFalse(UserRole.ADMINISTRATOR.hasRetailDashboard());
    }
}

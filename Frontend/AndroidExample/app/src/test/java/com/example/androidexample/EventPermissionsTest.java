package com.example.androidexample;
import org.junit.Test;
import static org.junit.Assert.*;
public class EventPermissionsTest {
    @Test public void recognizesOnlyBackendManagementRoles() {
        assertTrue(EventPermissions.manages("Staff")); assertTrue(EventPermissions.manages("Admin"));
        assertTrue(EventPermissions.manages("Leader"));
        for (String s : new String[]{null, "", "Student", "OWNER", "ADMIN", "staff"})
            assertFalse(EventPermissions.manages(s));
    }
}

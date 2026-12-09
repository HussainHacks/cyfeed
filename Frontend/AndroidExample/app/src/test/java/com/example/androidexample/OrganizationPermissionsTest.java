package com.example.androidexample;

import org.junit.Test;
import static org.junit.Assert.*;

public class OrganizationPermissionsTest {
    @Test public void onlyOwnerCanChangeKnownNonOwnerRoles() {
        assertTrue(OrganizationPermissions.changesRole("OWNER", "MEMBER"));
        assertTrue(OrganizationPermissions.changesRole("OWNER", "ADMIN"));
        for (String role : new String[]{"ADMIN", "MEMBER", "", null, "Student"})
            assertFalse(OrganizationPermissions.changesRole(role, "MEMBER"));
        for (String target : new String[]{"OWNER", "", null, "Student"})
            assertFalse(OrganizationPermissions.changesRole("OWNER", target));
    }
    @Test public void removalExcludesSelfOwnersAdminsAndInvalidIds() {
        assertTrue(OrganizationPermissions.removes("ADMIN", "MEMBER", 1, 2));
        assertTrue(OrganizationPermissions.removes("OWNER", "MEMBER", 1, 2));
        assertFalse(OrganizationPermissions.removes("MEMBER", "MEMBER", 1, 2));
        assertFalse(OrganizationPermissions.removes("ADMIN", "MEMBER", 1, 1));
        assertFalse(OrganizationPermissions.removes("OWNER", "ADMIN", 1, 2));
        assertFalse(OrganizationPermissions.removes("OWNER", "OWNER", 1, 2));
        assertFalse(OrganizationPermissions.removes("OWNER", "MEMBER", 1, 0));
    }
    @Test public void leavingRequiresRecognizedNonOwnerMembership() {
        assertTrue(OrganizationPermissions.leaves("MEMBER"));
        assertTrue(OrganizationPermissions.leaves("ADMIN"));
        assertFalse(OrganizationPermissions.leaves("OWNER"));
        assertFalse(OrganizationPermissions.leaves(""));
        assertFalse(OrganizationPermissions.leaves(null));
    }
}

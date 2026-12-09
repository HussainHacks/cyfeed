package com.example.androidexample;

import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;

public class OrganizationSearchTest {
    @Test public void searchIsTrimmedCaseInsensitiveAndNullSafe() {
        assertTrue(OrganizationSearch.matches("Coding Club", " CODING "));
        assertTrue(OrganizationSearch.matches("Coding Club", "club"));
        assertTrue(OrganizationSearch.matches(null, null));
        assertFalse(OrganizationSearch.matches(null, "coding"));
        assertFalse(OrganizationSearch.matches("Soccer Club", "coding"));
    }
    @Test public void nameOrderReversesAndTreatsCaseEqually() {
        assertTrue(OrganizationSearch.compareNames("Coding", "Soccer", false) < 0);
        assertTrue(OrganizationSearch.compareNames("Coding", "Soccer", true) > 0);
        assertEquals(0, OrganizationSearch.compareNames(" CODING ", "coding", false));
        assertEquals(0, OrganizationSearch.compareNames(null, "", false));
    }
    @Test public void matchingIsIndependentOfDeviceLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertTrue(OrganizationSearch.matches("CODING", "coding"));
        } finally { Locale.setDefault(original); }
    }
}

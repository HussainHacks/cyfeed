package com.example.androidexample;

import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;

public class EventSearchTest {
    @Test public void searchesNameAndLocationIgnoringCaseAndOuterSpaces() {
        assertTrue(EventSearch.matches("Cyclone Fall Kickoff", "Central Campus", "PARTY", "  kickoff ", ""));
        assertTrue(EventSearch.matches("Exam Prep", "Parks Library", "STUDY GROUP", "PARKS", ""));
        assertFalse(EventSearch.matches("Exam Prep", "Parks Library", "STUDY GROUP", "soccer", ""));
    }

    @Test public void combinesSearchWithExactCategory() {
        assertTrue(EventSearch.matches("Soccer Game", "MWL", " Sports ", "soccer", "SPORTS"));
        assertFalse(EventSearch.matches("Soccer Game", "MWL", "Sports", "soccer", "Party"));
        assertFalse(EventSearch.matches("Soccer Game", "MWL", "Sports club", "", "Sports"));
    }

    @Test public void emptyFiltersIncludeMissingFields() {
        assertTrue(EventSearch.matches(null, null, null, "  ", ""));
        assertFalse(EventSearch.matches(null, null, null, "Parks", ""));
    }

    @Test public void matchingIsIndependentOfDeviceLanguage() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("tr", "TR"));
            assertTrue(EventSearch.matches("LIBRARY", "", "SOCIAL", "library", "social"));
        } finally {
            Locale.setDefault(previous);
        }
    }
}

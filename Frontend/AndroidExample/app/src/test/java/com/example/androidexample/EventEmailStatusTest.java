package com.example.androidexample;

import org.junit.Test;
import static org.junit.Assert.*;

public class EventEmailStatusTest {
    @Test public void unavailableEmailNeverClaimsToHaveBeenSent() {
        for(String state:new String[]{"DISABLED","FAILED","INVALID_EMAIL","QUEUED","RETRYING","unknown"})
            assertFalse(EventEmailStatus.confirmation(state).startsWith("Confirmation email sent."));
    }
    @Test public void failuresKeepRegistrationOutcomeSeparate() {
        assertTrue(EventEmailStatus.confirmation("FAILED").contains("registration is still saved"));
        assertTrue(EventEmailStatus.confirmation("RETRYING").contains("registration is saved"));
        assertTrue(EventEmailStatus.confirmation("DISABLED").contains("registration is saved"));
    }
    @Test public void reminderExplainsOptOutMissingTimeAndLateRegistration() {
        assertTrue(EventEmailStatus.reminder("OPTED_OUT").contains("turned off"));
        assertTrue(EventEmailStatus.reminder("NO_START_TIME").contains("sets a start time"));
        assertTrue(EventEmailStatus.reminder("LATE_REGISTRATION").contains("no separate reminder"));
        assertTrue(EventEmailStatus.reminder("CANCELLED").contains("stopped"));
    }
    @Test public void unknownStatesDoNotPromiseScheduledOrSentEmail() {
        assertEquals("No email reminder is scheduled.",EventEmailStatus.reminder("future-state"));
        assertTrue(EventEmailStatus.confirmation("").contains("not available"));
        assertTrue(EventEmailStatus.confirmation("SENT").contains("spam folder"));
    }
}

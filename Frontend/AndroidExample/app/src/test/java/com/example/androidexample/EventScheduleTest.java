package com.example.androidexample;
import org.junit.Test;
import static org.junit.Assert.*;
public class EventScheduleTest {
    @Test public void formatsLeapDayAndAllowsServerFractions() {
        assertEquals("2028-02-29T09:05:00", EventSchedule.value(2028,2,29,9,5));
        assertTrue(EventSchedule.valid("2028-02-29T09:05:00.123456"));
        assertTrue(EventSchedule.valid("2028-02-29T09:05"));
        assertEquals(0, EventSchedule.compareStart("2028-02-29T09:05", "2028-02-29T09:05:00"));
    }
    @Test public void rejectsImpossibleDatesAndInvalidTimes() {
        for (String s : new String[]{"2026-02-29T09:00:00", "2026-13-01T09:00:00", "2026-01-01T25:00:00", "", "tomorrow", "2026-01-01T09:00:00Z"})
            assertFalse(s, EventSchedule.valid(s));
    }
    @Test public void displaysMissingTimeWithoutInventingOne() {
        assertEquals("Time not set", EventSchedule.display(null));
        assertEquals("2026-11-01 19:30 (event local time)", EventSchedule.display("2026-11-01T19:30:00"));
    }
    @Test public void sortsUnknownDatesLastAndUsesChronologicalOrder() {
        assertTrue(EventSchedule.compareStart("2026-12-01T00:00:00", "2027-01-01T00:00:00") < 0);
        assertTrue(EventSchedule.compareStart(null, "2026-12-01T00:00:00") > 0);
        assertTrue(EventSchedule.compareStart("2026-12-01T00:00:00", "bad") < 0);
        assertEquals(0, EventSchedule.compareStart(null, ""));
    }
}

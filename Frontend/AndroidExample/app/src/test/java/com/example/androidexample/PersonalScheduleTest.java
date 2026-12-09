package com.example.androidexample;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PersonalScheduleTest {
    private PersonalSchedule.Entry entry(long id,String start,String end,boolean cancelled) {
        return new PersonalSchedule.Entry(id,"Event "+id,"Parks","Study",start,end,cancelled);
    }
    @Test public void upcomingFilterDoesNotAssumeStartedIncompleteEventsAreOngoing() {
        String now="2026-12-10T10:00";
        assertFalse(PersonalSchedule.upcoming(entry(1,"2026-12-10T09:00","",false),now));
        assertTrue(PersonalSchedule.upcoming(entry(2,"2026-12-10T11:00","",false),now));
        assertTrue(PersonalSchedule.upcoming(entry(3,"2026-12-10T09:00","2026-12-10T11:00",false),now));
        assertFalse(PersonalSchedule.upcoming(entry(4,"2026-12-10T09:00",now,false),now));
        assertFalse(PersonalSchedule.upcoming(entry(5,"2026-12-10T11:00","",true),now));
        assertFalse(PersonalSchedule.upcoming(entry(6,"","",false),now));
    }
    @Test public void halfOpenIntervalsPermitBackToBackEvents_andDetectContainment() {
        var a=entry(1,"2026-12-10T09:00","2026-12-10T10:00",false);
        var adjacent=entry(2,"2026-12-10T10:00","2026-12-10T11:00",false);
        var inside=entry(3,"2026-12-10T09:15","2026-12-10T09:45",false);
        assertFalse(PersonalSchedule.overlaps(a,adjacent));assertFalse(PersonalSchedule.overlaps(adjacent,a));
        assertTrue(PersonalSchedule.overlaps(a,inside));assertTrue(PersonalSchedule.overlaps(inside,a));
    }
    @Test public void cancelledSameIdAndUnknownTimesNeverClaimKnownOverlap() {
        var a=entry(1,"2026-12-10T09:00","2026-12-10T10:00",false);
        assertFalse(PersonalSchedule.overlaps(a,a));
        assertFalse(PersonalSchedule.overlaps(a,entry(2,a.start,a.end,true)));
        assertFalse(PersonalSchedule.overlaps(a,entry(3,a.start,"",false)));
        assertFalse(entry(4,a.end,a.start,false).complete());
        assertFalse(entry(5,a.start,a.start,false).complete());
    }
    @Test public void overnightCalendarRangeExcludesMidnightEndingDay() {
        var overnight=entry(1,"2026-12-10T23:00","2026-12-11T01:00",false);
        assertTrue(PersonalSchedule.onDay(overnight,"2026-12-10"));assertTrue(PersonalSchedule.onDay(overnight,"2026-12-11"));
        var midnight=entry(2,"2026-12-10T23:00","2026-12-11T00:00",false);
        assertFalse(PersonalSchedule.onDay(midnight,"2026-12-11"));assertFalse(PersonalSchedule.onDay(overnight,"2026-12-12"));
    }
    @Test public void precisionNormalizationPreservesFractionsAndRejectsBadDates() {
        assertEquals(0,PersonalSchedule.compare("2026-12-10T09:00","2026-12-10T09:00:00.000"));
        assertTrue(PersonalSchedule.compare("2026-12-10T09:00:00.1","2026-12-10T09:00:00.09")>0);
        assertEquals("",PersonalSchedule.normalized("2026-02-30T09:00"));
        assertFalse(PersonalSchedule.onDay(entry(1,"","",false),"2026-12-10"));
    }
    @Test public void sortingIsStableChronologicalAndDoesNotModifyInput() {
        var late=entry(2,"2026-12-11T09:00","",false);var early=entry(1,"2026-12-10T09:00","",false);var unknown=entry(3,"","",false);
        List<PersonalSchedule.Entry> original=Arrays.asList(unknown,late,early);
        var sorted=PersonalSchedule.sorted(original);assertSame(early,sorted.get(0));assertSame(unknown,sorted.get(2));assertSame(unknown,original.get(0));
    }
    @Test public void conflictListContainsAllOverlapsWithoutSelfOrCancelledEntries() {
        var a=entry(1,"2026-12-10T09:00","2026-12-10T12:00",false);
        var b=entry(2,"2026-12-10T10:00","2026-12-10T11:00",false);
        var c=entry(3,"2026-12-10T11:30","2026-12-10T13:00",false);
        assertEquals(2,PersonalSchedule.conflicts(a,Arrays.asList(a,b,c,entry(4,a.start,a.end,true))).size());
    }
}

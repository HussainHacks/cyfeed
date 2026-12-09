package com.example.androidexample;
import org.junit.Test;
import static org.junit.Assert.*;
public class EventAttendanceTest {
    @Test public void enforcesCapacityIncludingUnlimited() {
        assertTrue(new EventAttendance(50,0,false,false).canJoin());
        assertTrue(new EventAttendance(9,10,false,false).canJoin());
        assertFalse(new EventAttendance(10,10,false,false).canJoin());
    }
    @Test public void excludesCanceledAndAlreadyAttending() {
        assertFalse(new EventAttendance(0,10,false,true).canJoin());
        assertFalse(new EventAttendance(1,10,true,false).canJoin());
    }
    @Test public void handlesOvercapacityWithoutNegativeSpots() {
        assertTrue(new EventAttendance(12,10,true,false).summary().contains("0 spots available"));
    }
    @Test(expected=IllegalArgumentException.class) public void rejectsInvalidTotals() {
        new EventAttendance(-1,10,false,false);
    }
}

package com.example.androidexample;

import org.junit.Test;
import static org.junit.Assert.*;

public class EventNotificationTest {
    @Test public void supportsExactlyTheThreeBackendEventTypes() {
        for (String type : new String[]{"NEW_EVENT", "EVENT_STARTING", "EVENT_CANCELLED"}) {
            assertTrue(EventNotification.knownType(type));
            assertNotNull(new EventNotification(type, 1, "Meetup", "Update", "", 0).title());
        }
        assertFalse(EventNotification.knownType("CHAT_MESSAGE"));
        assertFalse(EventNotification.knownType(null));
    }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownMessages() {
        new EventNotification("CHAT", 1, "Meetup", "Update", "", 0);
    }
    @Test(expected = IllegalArgumentException.class) public void rejectsInvalidEventIds() {
        new EventNotification("NEW_EVENT", 0, "Meetup", "Update", "", 0);
    }
    @Test(expected = IllegalArgumentException.class) public void rejectsEmptyMessage() {
        new EventNotification("NEW_EVENT", 1, "Meetup", "  ", "", 0);
    }
    @Test public void deduplicatesIdenticalPayloadButKeepsDifferentTransitions() {
        EventNotification first = new EventNotification("NEW_EVENT", 1, "Meetup", "Posted", "", 1);
        EventNotification replay = new EventNotification("NEW_EVENT", 1, "Meetup", "Posted", "", 2);
        EventNotification cancelled = new EventNotification("EVENT_CANCELLED", 1, "Meetup", "Cancelled", "", 2);
        assertEquals(first.key(), replay.key());
        assertNotEquals(first.key(), cancelled.key());
    }
    @Test(expected = IllegalArgumentException.class) public void boundsMessageSizeForSavedScreenState() {
        char[] chars = new char[2049]; java.util.Arrays.fill(chars, 'x');
        new EventNotification("NEW_EVENT", 1, "Meetup", new String(chars), "", 1);
    }
}

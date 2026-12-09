package com.example.androidexample;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class EventNotificationParsingTest {
    @Test public void acceptsStringEventIdFromBackendAndRoundTripsState() throws Exception {
        EventNotification item = EventNotification.parse("{\"type\":\"NEW_EVENT\",\"eventId\":\"42\","
                + "\"name\":\"Meetup\",\"message\":\"New event: Meetup\",\"startTime\":\"2026-11-01T18:00\"}");
        assertEquals(42, item.eventId);
        EventNotification restored = EventNotification.parse(item.toJson().toString());
        assertEquals(item.key(), restored.key());
        assertEquals(item.receivedAt, restored.receivedAt);
    }
    @Test public void rejectsMalformedOrUnsupportedPayloads() {
        for (String value : new String[]{"not json", "{}", "{\"type\":\"CHAT\",\"eventId\":1,\"message\":\"hi\"}"}) {
            try { EventNotification.parse(value); fail("Should reject " + value); }
            catch (Exception expected) { }
        }
    }
}

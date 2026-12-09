package com.example.androidexample;

import org.junit.Test;
import static org.junit.Assert.*;

public class NotificationEndpointTest {
    @Test public void usesTeamHostPortAndSignedInUser() {
        assertEquals("ws://example.edu:8080/ws/notifications?userId=42",
                NotificationEndpoint.forUser("http://example.edu:8080/", 42).toString());
    }
    @Test public void preservesHttpsAndApplicationContext() {
        assertEquals("wss://example.edu/cyfeed/ws/notifications?userId=7",
                NotificationEndpoint.forUser("https://example.edu/cyfeed/", 7).toString());
    }
    @Test public void rejectsNonHttpAddressesAndEmbeddedCredentials() {
        for (String address : new String[]{"file:///tmp/app", "ws://example.edu", "http://user:pass@example.edu",
                "http://example.edu?x=1", "http://example.edu#fragment", "http:///no-host"}) {
            try { NotificationEndpoint.forUser(address, 1); fail(address); }
            catch (IllegalArgumentException expected) { }
        }
    }
    @Test(expected = IllegalArgumentException.class) public void refusesMissingUser() {
        NotificationEndpoint.forUser("http://example.edu", -1);
    }
}

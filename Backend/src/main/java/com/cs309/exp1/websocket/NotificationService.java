package com.cs309.exp1.websocket;

import com.cs309.exp1.model.Event;
import com.sun.nio.sctp.NotificationHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Map;

@Service
public class NotificationService {
    private static final DateTimeFormatter PRETTY =
            DateTimeFormatter.ofPattern("EEE, MMM d 'at' h:mm a");

    @Autowired
    private NotificationSocket handler;

    public void eventPosted(Event e)    { send("NEW_EVENT", "New event: ", e); }
    public void eventStarting(Event e)  { send("EVENT_STARTING", "Starting soon: ", e); }
    public void eventCancelled(Event e) { send("EVENT_CANCELLED", "Cancelled: ", e); }

    private void send(String type, String prefix, Event e) {
        String when = e.getStartTime() == null ? "time TBA" : e.getStartTime().format(PRETTY);
        String name = e.getName() == null ? "Untitled event" : e.getName();
        handler.broadcast(Map.of(
                "type", type,
                "eventId", String.valueOf(e.getId()),
                "name", name,
                "startTime", e.getStartTime() == null ? "" : e.getStartTime().toString(),
                "message", prefix + name + " (" + when + ")"
        ));
    }
}

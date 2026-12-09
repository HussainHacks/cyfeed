package com.example.androidexample;

import org.json.JSONException;
import org.json.JSONObject;

/** Matches NotificationService's NEW_EVENT / EVENT_STARTING / EVENT_CANCELLED payload. */
final class EventNotification {
    final String type, message, name, startTime;
    final long eventId, receivedAt;
    EventNotification(String type, long eventId, String name, String message, String startTime, long receivedAt) {
        if (!knownType(type) || eventId <= 0 || message == null || message.trim().isEmpty())
            throw new IllegalArgumentException("Invalid notification");
        if (message.length() > 2048 || name == null || name.length() > 512 || startTime == null || startTime.length() > 80)
            throw new IllegalArgumentException("Invalid notification fields");
        this.type = type; this.eventId = eventId; this.name = name;
        this.message = message; this.startTime = startTime; this.receivedAt = receivedAt;
    }
    static boolean knownType(String type) {
        return "NEW_EVENT".equals(type) || "EVENT_STARTING".equals(type) || "EVENT_CANCELLED".equals(type);
    }
    static EventNotification parse(String payload) throws JSONException {
        JSONObject data = new JSONObject(payload);
        return new EventNotification(data.getString("type"), data.getLong("eventId"),
                data.optString("name", "Event"), data.getString("message"), data.optString("startTime", ""),
                data.optLong("receivedAt", System.currentTimeMillis()));
    }
    String key() { return type + "|" + eventId + "|" + startTime + "|" + message; }
    JSONObject toJson() throws JSONException {
        return new JSONObject().put("type", type).put("eventId", eventId).put("name", name)
                .put("message", message).put("startTime", startTime).put("receivedAt", receivedAt);
    }
    String title() {
        return "NEW_EVENT".equals(type) ? "New event" : "EVENT_STARTING".equals(type) ? "Starting soon" : "Event canceled";
    }
}

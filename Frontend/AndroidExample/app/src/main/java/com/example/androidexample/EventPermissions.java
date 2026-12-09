package com.example.androidexample;
/** Reflects current backend account roles; not a substitute for server authorization/ownership. */
final class EventPermissions {
    static boolean manages(String role) { return "Staff".equals(role) || "Leader".equals(role) || "Admin".equals(role); }
    private EventPermissions() { }
}

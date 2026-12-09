package com.example.androidexample;

/** Maps server delivery states to honest user-facing messages; SENT means SMTP accepted it. */
final class EventEmailStatus {
    static String confirmation(String code) {
        switch(code) {
            case "SENT": return "Confirmation email sent. Check your inbox or spam folder.";
            case "QUEUED": return "Confirmation email queued. Your registration is saved.";
            case "RETRYING": return "Email is delayed. We are retrying; your registration is saved.";
            case "FAILED": return "Confirmation email could not be sent. Your registration is still saved.";
            case "INVALID_EMAIL": return "Check the email address in your profile. Your registration is saved.";
            case "DISABLED": return "Email notifications are currently unavailable. Your registration is saved.";
            case "CANCELLED": return "This event is cancelled.";
            case "NOT_REQUESTED": return "This registration was created before email notifications were available.";
            default: return "Email status is not available. Refresh to check again.";
        }
    }
    static String reminder(String code) {
        switch(code) {
            case "SCHEDULED": return "A reminder is scheduled for 24 hours before the event.";
            case "SENT": return "Reminder email sent.";
            case "OPTED_OUT": return "Email reminder turned off for this registration.";
            case "NO_START_TIME": return "A reminder can be scheduled once the organizer sets a start time.";
            case "LATE_REGISTRATION": return "You registered within 24 hours of the event; no separate reminder is scheduled.";
            case "EVENT_PASSED": return "This event has already started. No further reminder is scheduled.";
            case "CANCELLED": return "Reminders stopped because the event is cancelled.";
            case "RETRYING": return "Reminder delivery is delayed and will be retried.";
            case "FAILED": return "The reminder could not be sent. Check the event details in CyFeed.";
            case "DISABLED": return "Email reminders are currently unavailable.";
            case "INVALID_EMAIL": return "Update your profile email to receive reminders.";
            default: return "No email reminder is scheduled.";
        }
    }
}

package com.example.androidexample;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** Local wall-clock date/time contract used by Spring's LocalDateTime (no timezone suffix). */
final class EventSchedule {
    static String value(int year, int month, int day, int hour, int minute) {
        String result = String.format(Locale.ROOT, "%04d-%02d-%02dT%02d:%02d:00", year, month, day, hour, minute);
        if (!valid(result)) throw new IllegalArgumentException("Invalid event date/time");
        return result;
    }
    static boolean valid(String value) {
        if (value == null || !value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2}(\\.\\d{1,9})?)?")) return false;
        String whole = value.length() == 16 ? value + ":00" : value.substring(0, 19);
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT);
        format.setLenient(false); ParsePosition pos = new ParsePosition(0);
        return format.parse(whole, pos) != null && pos.getIndex() == whole.length();
    }
    static String display(String value) {
        return valid(value) ? value.substring(0, 16).replace('T', ' ') + " (event local time)" : "Time not set";
    }
    static int compareStart(String left, String right) {
        boolean l = valid(left), r = valid(right);
        if (!l && !r) return 0;
        if (!l) return 1;
        if (!r) return -1;
        String a = left.length() == 16 ? left + ":00" : left.substring(0,19);
        String b = right.length() == 16 ? right + ":00" : right.substring(0,19);
        return a.compareTo(b);
    }
    private EventSchedule() { }
}

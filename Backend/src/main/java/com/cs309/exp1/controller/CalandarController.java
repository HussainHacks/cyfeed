package com.cs309.exp1.controller;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.repository.EventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;


@RestController
public class CalandarController {

    static final String GOOGLE_CALENDAR = "https://calendar.google.com/calendar/render";
    static final ZoneId CAMPUS_ZONE = ZoneId.of("America/Chicago");
    private static final DateTimeFormatter GOOGLE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    @Autowired
    private EventRepository eventRepository;

    @GetMapping("/events/{id}/google-calendar")
    public ResponseEntity<Void> openInGoogleCalendar(@PathVariable Long id) {
        Event event = eventRepository.findById(id).orElse(null);
        if (event == null || event.getStartTime() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(googleCalendarLink(event))).build();
    }

    static String googleCalendarLink(Event event) {
        LocalDateTime start = event.getStartTime();
        LocalDateTime end = event.getEndTime() != null && event.getEndTime().isAfter(start)
                ? event.getEndTime()
                : start.plusHours(1);
        String name = event.getName() == null || event.getName().isBlank() ? "CyFeed event" : event.getName();
        String title = event.isCancelled() ? "CANCELLED: " + name : name;

        return GOOGLE_CALENDAR + "?action=TEMPLATE"
                + "&text=" + encode(title)
                + "&dates=" + toUtc(start) + "/" + toUtc(end)
                + "&location=" + encode(event.getLocation())
                + "&details=" + encode("Added from CyFeed");
    }

    static String toUtc(LocalDateTime campusTime) {
        return campusTime.atZone(CAMPUS_ZONE).withZoneSameInstant(ZoneOffset.UTC).format(GOOGLE_TIME);
    }

    private static String encode(String text) {
        return URLEncoder.encode(text == null ? "" : text, StandardCharsets.UTF_8);
    }
}

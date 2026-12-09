package com.cs309.exp1.controller;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.model.RSVP;
import com.cs309.exp1.model.User;
import com.cs309.exp1.repository.EventRepository;
import com.cs309.exp1.repository.RSVPRepository;
import com.cs309.exp1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/events/{eventId}/rsvp")
public class RSVPController {

    @Autowired private RSVPRepository rsvpRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;

    @Autowired private com.cs309.exp1.email.EventEmailService emails;

    @org.springframework.transaction.annotation.Transactional
    @PostMapping("/{userId}")
    public ResponseEntity<?> rsvp(@PathVariable Long eventId, @PathVariable Long userId) {
        Event event = eventRepository.lockById(eventId).orElse(null);
        if (event == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Event not found"));
        }
        if (!userRepository.existsById(userId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User not found"));
        }
        if (event.isCancelled()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "This event has been cancelled"));
        }
        if (rsvpRepository.existsByEventIdAndUserId(eventId, userId)) {
            return ResponseEntity.ok(Map.of("message", "Already rsvp"));
        }
        if (event.getCapacity() > 0 && rsvpRepository.countByEvent(eventId) >= event.getCapacity()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Capacity exceeded"));
        }
        rsvpRepository.save(new RSVP(eventId, userId, emails.registrationTime() ));
        return ResponseEntity.ok(Map.of("message", "RSVP saved"));
    }

    @org.springframework.transaction.annotation.Transactional
    @DeleteMapping("/{userId}")
    public ResponseEntity<?> cancel(@PathVariable Long eventId, @PathVariable Long userId){
        if (!rsvpRepository.existsByEventIdAndUserId(eventId, userId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","Event not found"));
        }
        RSVP registration = rsvpRepository.findByEventIdAndUserId(eventId,userId).orElse(null);
        if (registration != null) {
            rsvpRepository.lockById(registration.getId());
            rsvpRepository.deleteByEventIdAndUserId(eventId,userId);
        }
        return ResponseEntity.ok(Map.of("message","Event has been cancelled"));
        }

    /** Updates only this RSVP's optional reminder preference, never the email address. */
    @org.springframework.transaction.annotation.Transactional
    @PutMapping("/{userId}/email-preferences")
    public ResponseEntity<?> emailPreferences(@PathVariable Long eventId, @PathVariable Long userId,
            @RequestBody Map<String,Object> body) {
        if (!(body.get("reminderEnabled") instanceof Boolean))
            return ResponseEntity.badRequest().body(Map.of("error","reminderEnabled must be a boolean"));
        RSVP found = rsvpRepository.findByEventIdAndUserId(eventId,userId).orElse(null);
        if(found==null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","Registration not found"));
        RSVP registration = rsvpRepository.lockById(found.getId()).orElse(null);
        Event event = eventRepository.findById(eventId).orElse(null);
        if(registration==null || event==null) return ResponseEntity.notFound().build();
        registration.setReminderEnabled((Boolean)body.get("reminderEnabled"));
        return ResponseEntity.ok(emails.status(event,registration,userRepository.findById(userId).orElse(null)));
    }

    @GetMapping("/RSVPList")
    public ResponseEntity<?> Summary(@PathVariable Long eventId, @RequestParam(required = false) Long userId) {
    Event event = eventRepository.findById(eventId).orElse(null);
    if (event == null) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Event not found"));
    }
    Map<String,Object> summary = new HashMap<>();
    summary.put("count",rsvpRepository.countByEvent(eventId));
    summary.put("capacity", event.getCapacity());
    summary.put("cancelled",event.isCancelled());
    summary.put("going",userId != null && rsvpRepository.existsByEventIdAndUserId(eventId, userId));
    summary.put("canViewAttendees", userRepository.canManage(userId));
    RSVP registration = userId == null ? null : rsvpRepository.findByEventIdAndUserId(eventId,userId).orElse(null);
    User recipient = userId == null ? null : userRepository.findById(userId).orElse(null);
    summary.put("eventName",event.getName());
    summary.put("eventLocation",event.getLocation());
    summary.put("eventCategory",event.getCategory());
    summary.put("eventStartTime",event.getStartTime()==null ? "" : event.getStartTime().toString());
    summary.putAll(emails.status(event,registration,recipient));
    return ResponseEntity.ok(summary);
    }

    @GetMapping
    public ResponseEntity<?> attendees(@PathVariable Long eventId, @RequestParam Long requesterId) {
        Event event = eventRepository.findById(eventId).orElse(null);
        if (event == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Event not found"));
        }
        if (!userRepository.canManage( requesterId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Only leaders and admins can see who RSVPed"));
        }

        List<RSVP> rsvps = rsvpRepository.findByEventIdOrderByCreatedAtAsc(eventId);


        List<Map<String, Object>> result = new ArrayList<>();
        for (RSVP r : rsvps) {
            Long userId = r.getUserId();
            User user = userRepository.findById(userId).orElse(null);

            if (user == null) continue;
            Map<String, Object> row = new LinkedHashMap<>();   // allows null email
            row.put("userId", user.getId());
            row.put("name", user.getName());
            row.put("email", user.getEmail());
            row.put("rsvpAt", r.getCreatedAt().toString());
            result.add(row);
        }
        return ResponseEntity.ok(result);
    }

}

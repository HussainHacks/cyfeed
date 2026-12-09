package com.cs309.exp1.controller;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.repository.EventRepository;
import com.cs309.exp1.websocket.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * EventController
 * REST Controller providing Full CRUD endpoints for Event management backed by H2 Database.
 */
@RestController
@RequestMapping("/events")
public class EventController {

    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private NotificationService notifications;

    @GetMapping
    public List<Event> getAllEvents() {
        return eventRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Event> getEventById(@PathVariable Long id) {
        return eventRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Event> createEvent(@RequestBody Event newEvent) {
        if (!validEndTime(newEvent.getStartTime(),newEvent.getEndTime()))
            return ResponseEntity.badRequest().build();
        newEvent.setId(null);
        newEvent.setCancelled(false);
        newEvent.setStartNotified(false);
        Event saved = eventRepository.save(newEvent);
        notifications.eventPosted(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Event> updateEvent(@PathVariable Long id, @RequestBody Event updatedEvent) {
        return eventRepository.findById(id)
                .<ResponseEntity<Event>>map(existing -> {
                    java.time.LocalDateTime start = updatedEvent.getStartTime()==null ? existing.getStartTime() : updatedEvent.getStartTime();
                    java.time.LocalDateTime end = updatedEvent.isEndTimeProvided() ? updatedEvent.getEndTime() : existing.getEndTime();
                    if (!validEndTime(start,end)) return ResponseEntity.<Event>badRequest().build();
                    existing.setEndTime(end);
                    existing.setName(updatedEvent.getName());
                    existing.setCategory(updatedEvent.getCategory());
                    existing.setLocation(updatedEvent.getLocation());
                    existing.setCapacity(updatedEvent.getCapacity());

                    if (updatedEvent.getOrgId() != null) {
                        existing.setOrgId(updatedEvent.getOrgId());
                    }
                    if (updatedEvent.getStartTime() != null && !updatedEvent.getStartTime().equals(existing.getStartTime())) {
                        existing.setStartTime(updatedEvent.getStartTime());
                        existing.setStartNotified(false);
                    }
                    Event saved = eventRepository.save(existing);
                    return ResponseEntity.ok(saved);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    private boolean validEndTime(java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return end==null || (start!=null && end.isAfter(start));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<Event> cancel(@PathVariable Long id) {
        return eventRepository.findById(id).map(exists -> {
            if (!exists.isCancelled()) {
                exists.setCancelled(true);
                eventRepository.save(exists);
                notifications.eventCancelled(exists);
            }
            return ResponseEntity.ok(exists);
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(@PathVariable Long id) {
        if (eventRepository.existsById(id)) {
            eventRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
}

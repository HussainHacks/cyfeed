package com.cs309.exp1.controller;

import com.cs309.exp1.repository.*;
import com.cs309.exp1.service.PersonalScheduleService;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/{userId}/schedule")
public class PersonalScheduleController {
    private final PersonalScheduleService schedules;
    private final UserRepository users;
    private final EventRepository events;
    public PersonalScheduleController(PersonalScheduleService schedules,UserRepository users,EventRepository events) {
        this.schedules=schedules;this.users=users;this.events=events;
    }
    @GetMapping public ResponseEntity<?> list(@PathVariable Long userId) {
        if(!users.existsById(userId)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(Map.of("events",schedules.registeredEvents(userId).stream().map(schedules::row).toList(),
                "timeZone",schedules.zone()));
    }
    @GetMapping("/conflicts") public ResponseEntity<?> conflicts(@PathVariable Long userId,@RequestParam Long eventId) {
        if(!users.existsById(userId)) return ResponseEntity.notFound().build();
        var candidate=events.findById(eventId).orElse(null);
        if(candidate==null) return ResponseEntity.notFound().build();
        var registered=schedules.registeredEvents(userId);
        var other=registered.stream().filter(e -> !e.getId().equals(eventId) && !e.isCancelled()).toList();
        return ResponseEntity.ok(Map.of("candidate",schedules.row(candidate),"timeZone",schedules.zone(),
                "candidateComplete",PersonalScheduleService.complete(candidate),
                "alreadyRegistered",registered.stream().anyMatch(e -> e.getId().equals(eventId)),
                "conflicts",other.stream().filter(e -> PersonalScheduleService.overlaps(candidate,e)).map(schedules::row).toList(),
                "incompleteEvents",other.stream().filter(e -> !PersonalScheduleService.complete(e)).map(schedules::row).toList()));
    }
}

package com.cs309.exp1.service;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class PersonalScheduleService {
    private final RSVPRepository registrations;
    private final EventRepository events;
    private final ZoneId zone;
    public PersonalScheduleService(RSVPRepository registrations, EventRepository events,
            @Value("${cyfeed.events.zone:America/Chicago}") String zone) {
        this.registrations=registrations;this.events=events;this.zone=ZoneId.of(zone);
    }
    public List<Event> registeredEvents(Long userId) {
        var ids=registrations.findByUserIdOrderByCreatedAtAsc(userId).stream().map(r -> r.getEventId()).toList();
        List<Event> list=new ArrayList<>(events.findAllById(ids));
        list.sort(Comparator.comparing(Event::getStartTime,Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Event::getId));
        return list;
    }
    public String zone() {return zone.getId();}
    public static boolean complete(Event e) {
        return e.getStartTime()!=null && e.getEndTime()!=null && e.getEndTime().isAfter(e.getStartTime());
    }
    /** Half-open intervals: an event ending at 2pm does not overlap one beginning at 2pm. */
    public static boolean overlaps(Event a,Event b) {
        return !a.isCancelled() && !b.isCancelled() && !Objects.equals(a.getId(),b.getId())
                && complete(a) && complete(b)
                && a.getStartTime().isBefore(b.getEndTime()) && b.getStartTime().isBefore(a.getEndTime());
    }
    public Map<String,Object> row(Event e) {
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("id",e.getId());result.put("name",e.getName());result.put("category",e.getCategory());
        result.put("location",e.getLocation());result.put("startTime",e.getStartTime());result.put("endTime",e.getEndTime());
        result.put("cancelled",e.isCancelled());result.put("timeComplete",complete(e));
        result.put("past",e.getEndTime()!=null && !e.getEndTime().isAfter(LocalDateTime.now(zone)));
        return result;
    }
}

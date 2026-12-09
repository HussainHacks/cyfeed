package com.cs309.exp1.websocket;

import com.cs309.exp1.model.Event;
import com.cs309.exp1.repository.EventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class EventScheduler {
    @Autowired private EventRepository eventRepository;
    @Autowired private NotificationService notifications;

    @Scheduled(fixedRate = 60_000)
    public void notifyStartingEvents() {
        LocalDateTime now = LocalDateTime.now();
        for (Event e : eventRepository
                .findByStartTimeBetweenAndStartNotifiedFalseAndCancelledFalse(now, now.plusMinutes(15))) {
            notifications.eventStarting(e);
            e.setStartNotified(true);
            eventRepository.save(e);
        }
    }
}

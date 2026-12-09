package com.cs309.exp1.email;

import com.cs309.exp1.repository.RSVPRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="cyfeed.email.worker-enabled",havingValue="true",matchIfMissing=true)
@Component
public class EventEmailWorker {
    private final RSVPRepository registrations;
    private final EventEmailService emails;
    private final boolean enabled;
    public EventEmailWorker(RSVPRepository registrations, EventEmailService emails,
            @Value("${cyfeed.email.enabled:false}") boolean enabled) {
        this.registrations=registrations;this.emails=emails;this.enabled=enabled;
    }
    @Scheduled(fixedDelayString="${cyfeed.email.poll-ms:60000}")
    public void deliverPendingEmails() {
        if(!enabled) return;
        // Read one bounded page at a time; never load every RSVP into memory.
        int page=0;
        org.springframework.data.domain.Page<com.cs309.exp1.model.RSVP> rows;
        do {
            rows=registrations.findAll(org.springframework.data.domain.PageRequest.of(page++,100,
                    org.springframework.data.domain.Sort.by("id")));
            for(var r:rows) {
                try {emails.deliver(r.getId());}
                catch(Exception e){LoggerFactory.getLogger(getClass()).warn("Email worker could not process registration {}",r.getId());}
            }
        } while(rows.hasNext());
    }
}

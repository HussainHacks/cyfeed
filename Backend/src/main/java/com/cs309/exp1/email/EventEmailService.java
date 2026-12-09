package com.cs309.exp1.email;

import com.cs309.exp1.model.*;
import com.cs309.exp1.repository.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SMTP runs only in the worker, never in the HTTP registration transaction. */
@Service
public class EventEmailService {
    private static final Logger log = LoggerFactory.getLogger(EventEmailService.class);
    private static final int MAX_ATTEMPTS = 5;
    private final RSVPRepository registrations;
    private final EventRepository events;
    private final UserRepository users;
    private final ObjectProvider<JavaMailSender> sender;
    private final Clock clock;
    private final boolean enabled;
    private final String from;
    private final ZoneId zone;

    public EventEmailService(RSVPRepository registrations, EventRepository events, UserRepository users,
            ObjectProvider<JavaMailSender> sender, Clock clock,
            @Value("${cyfeed.email.enabled:false}") boolean enabled,
            @Value("${cyfeed.email.from:}") String from,
            @Value("${cyfeed.events.zone:America/Chicago}") String zone) {
        this.registrations=registrations; this.events=events; this.users=users;
        this.sender=sender; this.clock=clock; this.enabled=enabled; this.from=from;
        this.zone=ZoneId.of(zone);
    }

    public Map<String,Object> status(Event event, RSVP registration, User user) {
        Map<String,Object> result = new LinkedHashMap<>();
        String confirmation;
        if (registration == null) confirmation="NOT_REGISTERED";
        else if (!registration.isEmailRequested()) confirmation="NOT_REQUESTED";
        else if (registration.getConfirmationSentAt()!=null) confirmation="SENT";
        else if (!enabled) confirmation="DISABLED";
        else if (!validEmail(user)) confirmation="INVALID_EMAIL";
        else if (event.isCancelled()) confirmation="CANCELLED";
        else if (registration.getConfirmationAttempts()>=MAX_ATTEMPTS) confirmation="FAILED";
        else confirmation=registration.getConfirmationAttempts()>0 ? "RETRYING" : "QUEUED";
        result.put("confirmationEmailStatus", confirmation);
        result.put("eventTimeZone",zone.getId());
        result.put("reminderEnabled",registration != null && registration.isReminderEnabled());
        result.put("emailPreferencesSupported",true);
        result.put("reminderEmailStatus", reminderStatus(event,registration,user));
        if(event.getStartTime()!=null) result.put("reminderScheduledAt", reminderTime(event).toString());
        return result;
    }
    private String reminderStatus(Event event, RSVP r, User user) {
        if(r==null) return "NOT_REGISTERED";
        if(!r.isEmailRequested()) return "NOT_REQUESTED";
        if(!r.isReminderEnabled()) return "OPTED_OUT";
        if(event.isCancelled()) return "CANCELLED";
        if(event.getStartTime()==null) return "NO_START_TIME";
        if(!event.getStartTime().atZone(zone).toInstant().isAfter(clock.instant())) return "EVENT_PASSED";
        if(event.getStartTime().equals(r.getReminderSentForStart())) return "SENT";
        if(!enabled) return "DISABLED";
        if(!validEmail(user)) return "INVALID_EMAIL";
        // Registrations inside the 24-hour window already receive a confirmation.
        if(r.getCreatedAt().atZone(zone).toInstant().isAfter(reminderTime(event))) return "LATE_REGISTRATION";
        if(r.getReminderAttempts()>=MAX_ATTEMPTS) return "FAILED";
        return r.getReminderAttempts()>0 ? "RETRYING" : "SCHEDULED";
    }
    public LocalDateTime registrationTime() { return LocalDateTime.ofInstant(clock.instant(),zone); }
    private String fingerprint(Event e) {
        // Compact fixed-size hash; detects edits without storing recipient data or large text.
        String details=List.of(String.valueOf(e.getName()),String.valueOf(e.getCategory()),
                String.valueOf(e.getLocation()),String.valueOf(e.getStartTime()),String.valueOf(e.getOrgId()),
                String.valueOf(e.getCapacity()),String.valueOf(e.isCancelled())).toString();
        try {return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(details.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private Instant reminderTime(Event e) {return e.getStartTime().atZone(zone).toInstant().minus(Duration.ofHours(24));}
    private boolean validEmail(User u) {
        if(u==null || u.getEmail()==null) return false;
        try {var a=new jakarta.mail.internet.InternetAddress(u.getEmail(),true);a.validate();return a.getAddress().contains("@");}
        catch(Exception e){return false;}
    }
    private boolean ready(Instant next,int attempts,Instant now) {
        return attempts<MAX_ATTEMPTS && (next==null || !next.isAfter(now));
    }

    @Transactional
    public void deliver(Long registrationId) {
        if(!enabled) return;
        // Serializes workers for one RSVP and prevents duplicate sends on normal retries.
        RSVP r=registrations.lockById(registrationId).orElse(null);
        if(r==null || !r.isEmailRequested()) return;
        Event event=events.findById(r.getEventId()).orElse(null);
        User user=users.findById(r.getUserId()).orElse(null);
        if(event==null || !validEmail(user)) return;
        Instant now=clock.instant();
        String current=fingerprint(event);
        if(event.getStartTime()!=null && !event.getStartTime().equals(r.getReminderAttemptForStart())) {
            r.setReminderAttemptForStart(event.getStartTime());r.setReminderAttempts(0);r.setReminderRetryAt(null);
        }
        boolean changed = r.getLastNotifiedEvent()!=null && !current.equals(r.getLastNotifiedEvent());
        if((event.isCancelled() && !current.equals(r.getLastNotifiedEvent())) || changed) {
            if(ready(r.getUpdateRetryAt(),r.getUpdateAttempts(),now)) {
                try {send(event,r,user,event.isCancelled()?"CANCELLED":"UPDATED");
                    r.setLastNotifiedEvent(current);r.setUpdateAttempts(0);r.setUpdateRetryAt(null);}
                catch(Exception failure){r.setUpdateAttempts(r.getUpdateAttempts()+1);
                    r.setUpdateRetryAt(now.plusSeconds(60L << Math.min(r.getUpdateAttempts()-1,4)));
                    log.warn("Event update email failed for registration {}",r.getId());}
            }
        }
        if(event.isCancelled()) return;
        if(r.getConfirmationSentAt()==null && ready(r.getConfirmationRetryAt(),r.getConfirmationAttempts(),now)) {
            try {send(event,r,user,"CONFIRMED");r.setConfirmationSentAt(now);r.setConfirmationRetryAt(null);r.setLastNotifiedEvent(current);}
            catch(Exception failure){
                r.setConfirmationAttempts(r.getConfirmationAttempts()+1);
                r.setConfirmationRetryAt(now.plusSeconds(60L << Math.min(r.getConfirmationAttempts()-1,4)));
                log.warn("Confirmation email attempt failed for registration {}",r.getId());
            }
        }
        if(r.isReminderEnabled() && event.getStartTime()!=null && !event.getStartTime().equals(r.getReminderSentForStart())
                && !reminderTime(event).isAfter(now) && event.getStartTime().atZone(zone).toInstant().isAfter(now)
                && !r.getCreatedAt().atZone(zone).toInstant().isAfter(reminderTime(event))
                && ready(r.getReminderRetryAt(),r.getReminderAttempts(),now)) {
            try {send(event,r,user,"REMINDER");r.setReminderSentForStart(event.getStartTime());r.setReminderRetryAt(null);}
            catch(Exception failure){
                r.setReminderAttempts(r.getReminderAttempts()+1);
                r.setReminderRetryAt(now.plusSeconds(60L << Math.min(r.getReminderAttempts()-1,4)));
                log.warn("Reminder email attempt failed for registration {}",r.getId());
            }
        }
    }
    private void send(Event event, RSVP r, User user, String type) {
        JavaMailSender mail=sender.getIfAvailable();
        if(mail==null || from.isBlank()) throw new IllegalStateException("SMTP is not configured");
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom(from); message.setTo(user.getEmail());
        String name=event.getName()==null?"Campus event":event.getName().replaceAll("[\\r\\n]"," ");
        String prefix = switch(type) {
            case "REMINDER" -> "Event reminder: "; case "CANCELLED" -> "Event cancelled: ";
            case "UPDATED" -> "Event details changed: "; default -> "Registration confirmed: ";
        };
        message.setSubject(prefix+name);
        String introduction = switch(type) {
            case "REMINDER" -> "Your registered event is coming up. Here are the current details.";
            case "CANCELLED" -> "This event has been cancelled. Do not attend; no further reminders will be sent.";
            case "UPDATED" -> "The organizer changed this event. Please review the updated details below.";
            default -> "Your event registration was successful.";
        };
        String time=event.getStartTime()==null ? "Not scheduled yet" :
                event.getStartTime().atZone(zone).format(DateTimeFormatter.ofPattern("EEEE, MMMM d, uuuu 'at' h:mm a z",Locale.US));
        String organization=event.getOrg()==null?"Not linked to an organization":event.getOrg().getName();
        message.setText("Hi "+user.getName()+",\n\n"
                +introduction
                +"\n\nEvent: "+event.getName()+"\nCategory: "+event.getCategory()+"\nLocation: "+event.getLocation()
                +"\nDate and time: "+time+"\nTime zone: "+zone.getId()+"\nOrganization: "+organization
                +"\nCapacity: "+(event.getCapacity()==0?"Open attendance":event.getCapacity())
                +"\nEvent ID: "+event.getId()+"\nRegistration ID: "+r.getId()
                +"\n\nCheck CyFeed for the latest details or to cancel your RSVP.\nCyFeed");
        mail.send(message);
    }
}

package com.cs309.exp1.email;

import com.cs309.exp1.model.*;
import com.cs309.exp1.repository.*;
import com.cs309.exp1.controller.RSVPController;
import org.junit.*;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import java.time.*;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"cyfeed.email.enabled=true","cyfeed.email.from=cyfeed@example.test",
        "cyfeed.email.worker-enabled=false","spring.mail.host=localhost"})
@Import(EventEmailIntegrationTest.Config.class)
public class EventEmailIntegrationTest {
    @TestConfiguration static class Config {
        @Bean @Primary MutableClock testClock(){return new MutableClock();}
        @Bean @Primary RecordingMail testMail(){return new RecordingMail();}
    }
    static class MutableClock extends Clock {
        Instant time=Instant.parse("2026-12-07T18:00:00Z");
        public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone){return this;}
        public Instant instant(){return time;}
    }
    static class RecordingMail extends JavaMailSenderImpl {
        final List<SimpleMailMessage> messages=new ArrayList<>();boolean fail;
        @Override public void send(SimpleMailMessage m) {
            if(fail)throw new MailSendException("Simulated SMTP outage");
            messages.add(new SimpleMailMessage(m));
        }
    }
    @Autowired RSVPRepository registrations;
    @Autowired EventRepository events;
    @Autowired UserRepository users;
    @Autowired EventEmailService emails;
    @Autowired RSVPController controller;
    @Autowired MutableClock clock;
    @Autowired RecordingMail mail;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    Event event;User user;RSVP registration;
    @Before public void setup(){
        mail.messages.clear();mail.fail=false;clock.time=Instant.parse("2026-12-07T18:00:00Z");
        registrations.deleteAll();
        user=users.save(new User("Email Test","recipient@example.test","test-only","CS",""));
        event=events.save(new Event("Robotics Night","Engineering","Howe Hall",10,
                LocalDateTime.of(2026,12,9,12,0),false,false));
        registration=registrations.save(new RSVP(event.getId(),user.getId(),emails.registrationTime()));
    }
    @Test public void confirmationContainsDetails_andRepeatedWorkerDoesNotDuplicate(){
        emails.deliver(registration.getId());emails.deliver(registration.getId());
        assertEquals(1,mail.messages.size());
        SimpleMailMessage m=mail.messages.get(0);
        assertEquals(user.getEmail(),m.getTo()[0]);
        for(String detail:List.of("Robotics Night","Engineering","Howe Hall","America/Chicago","Registration ID:","12:00 PM"))
            assertTrue("Missing "+detail,m.getText().contains(detail));
        assertTrue(m.getText().contains("\n\n"));
        assertEquals("SENT",emails.status(event,registrations.findById(registration.getId()).orElseThrow(),user).get("confirmationEmailStatus"));
    }
    @Test public void smtpFailurePreservesRegistration_andRetriesAfterBackoff(){
        mail.fail=true;emails.deliver(registration.getId());
        assertTrue(registrations.existsById(registration.getId()));
        RSVP failed=registrations.findById(registration.getId()).orElseThrow();
        assertNull(failed.getConfirmationSentAt());assertEquals(1,failed.getConfirmationAttempts());
        mail.fail=false;emails.deliver(registration.getId());assertEquals(0,mail.messages.size());
        clock.time=clock.time.plusSeconds(61);emails.deliver(registration.getId());assertEquals(1,mail.messages.size());
    }
    @Test public void reminderIsDueAt24Hours_notEarlier_andOnlyOnce(){
        emails.deliver(registration.getId());
        clock.time=Instant.parse("2026-12-08T17:59:59Z");emails.deliver(registration.getId());assertEquals(1,mail.messages.size());
        clock.time=Instant.parse("2026-12-08T18:00:00Z");emails.deliver(registration.getId());emails.deliver(registration.getId());
        assertEquals(2,mail.messages.size());assertTrue(mail.messages.get(1).getSubject().startsWith("Event reminder:"));
    }
    @Test public void cancellationSendsOneAlert_andStopsReminders(){
        emails.deliver(registration.getId());event.setCancelled(true);events.save(event);
        clock.time=Instant.parse("2026-12-08T18:00:00Z");emails.deliver(registration.getId());emails.deliver(registration.getId());
        assertEquals(2,mail.messages.size());assertTrue(mail.messages.get(1).getSubject().startsWith("Event cancelled:"));
        assertNull(registrations.findById(registration.getId()).orElseThrow().getReminderSentForStart());
    }
    @Test public void eventEditNotifiesLatestDetails_once_andReschedulesReminder(){
        emails.deliver(registration.getId());event.setLocation("Parks Library");event.setStartTime(event.getStartTime().plusDays(1));events.save(event);
        emails.deliver(registration.getId());emails.deliver(registration.getId());
        assertEquals(2,mail.messages.size());assertTrue(mail.messages.get(1).getText().contains("Parks Library"));
        clock.time=Instant.parse("2026-12-08T18:00:00Z");emails.deliver(registration.getId());assertEquals(2,mail.messages.size());
        clock.time=Instant.parse("2026-12-09T18:00:00Z");emails.deliver(registration.getId());assertEquals(3,mail.messages.size());
    }
    @Test public void optOutPersists_andCancelledRsvpCannotReceiveMoreMail(){
        assertEquals(200,controller.emailPreferences(event.getId(),user.getId(),Map.of("reminderEnabled",false)).getStatusCode().value());
        assertFalse(registrations.findById(registration.getId()).orElseThrow().isReminderEnabled());
        emails.deliver(registration.getId());clock.time=Instant.parse("2026-12-08T18:00:00Z");emails.deliver(registration.getId());assertEquals(1,mail.messages.size());
        controller.cancel(event.getId(),user.getId());emails.deliver(registration.getId());assertEquals(1,mail.messages.size());
    }
    @Test public void existingRegistrationAndInvalidRecipientDoNotSend(){
        registration.setEmailRequested(false);registrations.save(registration);emails.deliver(registration.getId());assertTrue(mail.messages.isEmpty());
        registration.setEmailRequested(true);registrations.save(registration);user.setEmail("invalid");users.save(user);
        emails.deliver(registration.getId());assertTrue(mail.messages.isEmpty());
        assertEquals("INVALID_EMAIL",emails.status(event,registration,user).get("confirmationEmailStatus"));
    }
    @Test public void duplicateRsvpDoesNotRequeueConfirmation_andMalformedPreferenceIsRejected(){
        emails.deliver(registration.getId());
        assertEquals(200,controller.rsvp(event.getId(),user.getId()).getStatusCode().value());
        assertEquals(1,registrations.countByEvent(event.getId()));
        emails.deliver(registration.getId());assertEquals(1,mail.messages.size());
        assertEquals(400,controller.emailPreferences(event.getId(),user.getId(),Map.of("reminderEnabled","yes")).getStatusCode().value());
    }
    @Test public void lateRegistrationGetsConfirmationWithoutImmediateExtraReminder() {
        registration.setCreatedAt(LocalDateTime.of(2026,12,9,0,0));registrations.save(registration);
        clock.time=Instant.parse("2026-12-09T07:00:00Z");
        emails.deliver(registration.getId());
        assertEquals(1,mail.messages.size());
        assertEquals("LATE_REGISTRATION",emails.status(event,registration,user).get("reminderEmailStatus"));
    }
    @Test public void repeatedSmtpFailuresStopAfterFiveAttempts() {
        mail.fail=true;
        for(int i=0;i<8;i++){emails.deliver(registration.getId());clock.time=clock.time.plusSeconds(1000);}
        RSVP failed=registrations.findById(registration.getId()).orElseThrow();
        assertEquals(5,failed.getConfirmationAttempts());assertNull(failed.getConfirmationSentAt());
        assertEquals("FAILED",emails.status(event,failed,user).get("confirmationEmailStatus"));
    }
    @Test public void confirmationTravelsThroughRealLocalSmtpTransport() throws Exception {
        // Local-only SMTP sink: validates the JavaMail transport, not just a mocked send call.
        try(var server=new java.net.ServerSocket(0,1,java.net.InetAddress.getLoopbackAddress())) {
            server.setSoTimeout(10000);
            var executor=java.util.concurrent.Executors.newSingleThreadExecutor();
            try {
                var received=executor.submit(() -> {
                    StringBuilder wire=new StringBuilder();
                    try(var socket=server.accept()) {
                        socket.setSoTimeout(10000);
                        var input=new java.io.BufferedReader(new java.io.InputStreamReader(socket.getInputStream(),java.nio.charset.StandardCharsets.UTF_8));
                        var output=new java.io.OutputStreamWriter(socket.getOutputStream(),java.nio.charset.StandardCharsets.UTF_8);
                        output.write("220 localhost SMTP ready\r\n");output.flush();
                        boolean data=false;String line;
                        while((line=input.readLine())!=null) {
                            if(data) {
                                if(line.equals(".")){data=false;output.write("250 accepted\r\n");output.flush();}
                                else wire.append(line).append('\n');
                            } else if(line.startsWith("DATA")){data=true;output.write("354 send message\r\n");output.flush();}
                            else if(line.startsWith("QUIT")){output.write("221 bye\r\n");output.flush();break;}
                            else {output.write("250 OK\r\n");output.flush();}
                        }
                    }
                    return wire.toString();
                });
                var transport=new JavaMailSenderImpl();transport.setHost("127.0.0.1");transport.setPort(server.getLocalPort());
                transport.getJavaMailProperties().setProperty("mail.smtp.timeout","5000");
                var factory=new org.springframework.beans.factory.support.StaticListableBeanFactory();
                factory.addBean("localSmtp",transport);
                var service=new EventEmailService(registrations,events,users,
                        factory.getBeanProvider(org.springframework.mail.javamail.JavaMailSender.class),clock,true,"cyfeed@example.test","America/Chicago");
                new org.springframework.transaction.support.TransactionTemplate(transactionManager).execute(status -> {service.deliver(registration.getId());return null;});
                String wire=received.get(10,java.util.concurrent.TimeUnit.SECONDS);
                assertTrue(wire.contains("To: recipient@example.test"));
                assertTrue(wire.contains("Subject: Registration confirmed: Robotics Night"));
                assertTrue(wire.contains("Howe Hall"));
                assertNotNull(registrations.findById(registration.getId()).orElseThrow().getConfirmationSentAt());
            } finally {executor.shutdownNow();}
        }
    }

}

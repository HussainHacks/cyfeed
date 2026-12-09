package com.cs309.exp1.schedule;

import com.cs309.exp1.model.*;
import com.cs309.exp1.repository.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.http.*;
import org.json.*;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
public class PersonalScheduleIntegrationTest {
    @Autowired TestRestTemplate http;
    @Autowired UserRepository users;
    @Autowired EventRepository events;
    @Autowired RSVPRepository registrations;
    User alice,bob;
    @Before public void setup(){
        registrations.deleteAll();
        alice=users.save(new User("Schedule A","schedule-a@example.test","test","CS",""));
        bob=users.save(new User("Schedule B","schedule-b@example.test","test","CS",""));
    }
    Event event(String name,String start,String end,boolean cancelled){
        Event e=new Event(name,"Study","Parks Library",20,start==null?null:LocalDateTime.parse(start),cancelled,false);
        e.setEndTime(end==null?null:LocalDateTime.parse(end));return events.save(e);
    }
    void register(User u,Event e){registrations.save(new RSVP(e.getId(),u.getId(),LocalDateTime.now()));}
    String base(){return "/users/"+alice.getId()+"/schedule";}
    JSONObject get(String path) throws Exception {
        ResponseEntity<String> r=http.getForEntity(path,String.class);assertEquals(200,r.getStatusCode().value());return new JSONObject(r.getBody());
    }
    @Test public void scheduleListsOnlyThisUsersRegistrations_sortedWithUnscheduledLast() throws Exception {
        Event late=event("Later","2026-12-12T15:00","2026-12-12T16:00",false);
        Event early=event("Early","2026-12-10T09:00","2026-12-10T10:00",false);
        Event unknown=event("Unknown",null,null,false);
        Event other=event("Other user's event","2026-12-10T10:00","2026-12-10T11:00",false);
        register(alice,late);register(alice,unknown);register(alice,early);register(bob,other);
        JSONArray rows=get(base()).getJSONArray("events");assertEquals(3,rows.length());
        assertEquals(early.getId().longValue(),rows.getJSONObject(0).getLong("id"));
        assertEquals(late.getId().longValue(),rows.getJSONObject(1).getLong("id"));
        assertTrue(rows.getJSONObject(2).isNull("startTime"));assertFalse(rows.getJSONObject(2).getBoolean("timeComplete"));
        assertEquals("America/Chicago",get(base()).getString("timeZone"));
    }
    @Test public void overlapExcludesBackToBackCancelledAndOtherUsersEvents() throws Exception {
        Event adjacent=event("Adjacent","2026-12-10T09:00","2026-12-10T10:00",false);
        Event overlap=event("Overlapping","2026-12-10T10:30","2026-12-10T11:30",false);
        Event cancelled=event("Cancelled","2026-12-10T10:00","2026-12-10T12:00",true);
        Event other=event("Other user","2026-12-10T10:00","2026-12-10T12:00",false);
        Event candidate=event("Candidate","2026-12-10T10:00","2026-12-10T11:00",false);
        register(alice,adjacent);register(alice,overlap);register(alice,cancelled);register(bob,other);
        JSONObject data=get(base()+"/conflicts?eventId="+candidate.getId());
        assertEquals(1,data.getJSONArray("conflicts").length());
        assertEquals(overlap.getId().longValue(),data.getJSONArray("conflicts").getJSONObject(0).getLong("id"));
        assertTrue(data.getBoolean("candidateComplete"));assertFalse(data.getBoolean("alreadyRegistered"));
        register(alice,candidate);
        assertTrue(get(base()+"/conflicts?eventId="+candidate.getId()).getBoolean("alreadyRegistered"));
        assertEquals(1,get(base()+"/conflicts?eventId="+candidate.getId()).getJSONArray("conflicts").length());
    }
    @Test public void missingEndTimesAreExplicitlyIncomplete_notReportedAsSafe() throws Exception {
        Event unknown=event("Missing end","2026-12-10T09:00",null,false);register(alice,unknown);
        Event candidate=event("Candidate","2026-12-10T10:00",null,false);
        JSONObject data=get(base()+"/conflicts?eventId="+candidate.getId());
        assertFalse(data.getBoolean("candidateComplete"));assertEquals(1,data.getJSONArray("incompleteEvents").length());
        assertEquals(0,data.getJSONArray("conflicts").length());
    }
    @Test public void endTimeValidationRejectsZeroAndNegativeRangesWithoutChangingEvent() throws Exception {
        Event e=event("Original","2026-12-10T09:00","2026-12-10T10:00",false);
        Map<String,Object> body=new HashMap<>();body.put("name","Changed");body.put("category","Study");body.put("location","Parks");body.put("capacity",10);
        body.put("startTime","2026-12-10T11:00:00");body.put("endTime","2026-12-10T11:00:00");
        assertEquals(400,http.postForEntity("/events",body,String.class).getStatusCode().value());
        body.put("endTime","2026-12-10T10:00:00");
        assertEquals(400,http.exchange("/events/"+e.getId(),HttpMethod.PUT,new HttpEntity<>(body),String.class).getStatusCode().value());
        assertEquals("Original",events.findById(e.getId()).orElseThrow().getName());
        // Older clients omitting endTime retain the existing value.
        body.put("startTime","2026-12-10T09:30:00");body.remove("endTime");
        assertEquals(200,http.exchange("/events/"+e.getId(),HttpMethod.PUT,new HttpEntity<>(body),String.class).getStatusCode().value());
        assertEquals(LocalDateTime.parse("2026-12-10T10:00"),events.findById(e.getId()).orElseThrow().getEndTime());
        body.put("endTime",null);
        assertEquals(200,http.exchange("/events/"+e.getId(),HttpMethod.PUT,new HttpEntity<>(body),String.class).getStatusCode().value());
        assertNull(events.findById(e.getId()).orElseThrow().getEndTime());
    }
    @Test public void cancelledRegistrationStaysVisibleButDoesNotConflict_andMissingResourcesReturn404() throws Exception {
        Event e=event("Cancelled","2026-12-10T09:00","2026-12-10T10:00",true);register(alice,e);
        assertTrue(get(base()).getJSONArray("events").getJSONObject(0).getBoolean("cancelled"));
        assertEquals(404,http.getForEntity("/users/999999999/schedule",String.class).getStatusCode().value());
        assertEquals(404,http.getForEntity(base()+"/conflicts?eventId=999999999",String.class).getStatusCode().value());
    }
}

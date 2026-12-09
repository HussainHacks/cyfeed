package com.cs309.exp1;

import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.junit4.SpringRunner;

import static org.junit.Assert.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)

public class AlexSystemTest {
    @LocalServerPort
    int port;

    @Before
    public void setUp() {
        RestAssured.port = port;
        RestAssured.baseURI = "http://localhost";
        RestAssured.requestSpecification = new RequestSpecBuilder()
                .addHeader("X-API-KEY", "cyfeed-secret-api-key-2026")
                .build();
    }
    private JSONArray getArray(Response res) throws JSONException {
        assertEquals(200, res.getStatusCode());
        return new JSONArray(res.getBody().asString());
    }

    private boolean containsId(JSONArray array, String key, long id) throws JSONException {
        for (int i = 0; i < array.length(); i++) {
            if (array.getJSONObject(i).getLong(key) == id) {
                return true;
            }
        }
        return false;
    }

    private long createUser(String name, String email, String role) throws JSONException {
        JSONObject user = new JSONObject();
        user.put("name", name);
        user.put("email", email);
        user.put("password", "pass123");
        user.put("major", "Computer Science");
        user.put("bio", "Iowa State student");
        if (role != null) {
            user.put("role", role);
        }
        Response res = RestAssured.given().contentType(ContentType.JSON).body(user.toString())
                .when().post("/users");
        assertEquals(201, res.getStatusCode());
        return new JSONObject(res.getBody().asString()).getLong("id");
    }

    private long createEvent(String name, int capacity) throws JSONException {
        JSONObject event = new JSONObject();
        event.put("name", name);
        event.put("category", "Workshop");
        event.put("location", "Hoover Hall");
        event.put("capacity", capacity);
        event.put("startTime", "2027-03-01T17:00:00");
        Response res = RestAssured.given().contentType(ContentType.JSON).body(event.toString())
                .when().post("/events");
        assertEquals(201, res.getStatusCode());
        return new JSONObject(res.getBody().asString()).getLong("id");
    }

    private long createOrg(String name) throws JSONException {
        JSONObject org = new JSONObject();
        org.put("name", name);
        org.put("description", "Student organization");
        org.put("email", "robotics" + name.replaceAll("\\D", "") + "@iastate.edu");
        Response res = RestAssured.given().contentType(ContentType.JSON).body(org.toString())
                .when().post("/orgs");
        assertEquals(201, res.getStatusCode());
        return new JSONObject(res.getBody().asString()).getLong("id");
    }

    private Response postJoin(long orgId, long userId) throws JSONException {
        JSONObject body = new JSONObject();
        body.put("userId", userId);
        return RestAssured.given().contentType(ContentType.JSON).body(body.toString())
                .when().post("/orgs/" + orgId + "/members");
    }

    private JSONObject joinOrg(long orgId, long userId) throws JSONException {
        Response res = postJoin(orgId, userId);
        assertEquals(201, res.getStatusCode());
        return new JSONObject(res.getBody().asString());
    }

    private Response changeRole(long orgId, long actorId, long targetId, String role) throws JSONException {
        JSONObject body = new JSONObject();
        body.put("role", role);
        return RestAssured.given().contentType(ContentType.JSON).body(body.toString())
                .queryParam("actorId", actorId)
                .when().put("/orgs/" + orgId + "/members/" + targetId);
    }

    private Response removeMember(long orgId, long targetId, long actorId) {
        return RestAssured.given().queryParam("actorId", actorId)
                .when().delete("/orgs/" + orgId + "/members/" + targetId);
    }

    private Response rsvp(long eventId, long userId) {
        return RestAssured.given().when().post("/events/" + eventId + "/rsvp/" + userId);
    }

    @Test
    public void testOrgCrudLifecycle() throws JSONException {
        long ts = System.currentTimeMillis();
        long orgId = createOrg("Cyclone Robotics Club " + ts);

        Response getRes = RestAssured.given().when().get("/orgs/" + orgId);
        assertEquals(200, getRes.getStatusCode());
        JSONObject org = new JSONObject(getRes.getBody().asString());
        assertEquals("Cyclone Robotics Club " + ts, org.getString("name"));
        assertEquals("robotics" + ts + "@iastate.edu", org.getString("email"));

        JSONArray all = getArray(RestAssured.given().when().get("/orgs"));
        assertTrue(containsId(all, "id", orgId));

        JSONObject update = new JSONObject();
        update.put("name", "Cyclone Robotics " + ts);
        update.put("description", "Iowa State Robotics");
        Response updateRes = RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/orgs/" + orgId);
        assertEquals(200, updateRes.getStatusCode());
        JSONObject updated = new JSONObject(updateRes.getBody().asString());
        assertEquals("Cyclone Robotics " + ts, updated.getString("name"));
        assertEquals("Iowa State Robotics", updated.getString("description"));

        Response eventsRes = RestAssured.given().when().get("/orgs/" + orgId + "/events");
        assertEquals(200, eventsRes.getStatusCode());
        new JSONArray(eventsRes.getBody().asString()); // valid JSON array

        assertEquals(204, RestAssured.given().when().delete("/orgs/" + orgId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/orgs/" + orgId).getStatusCode());
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/orgs/" + orgId).getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/orgs/" + orgId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/orgs/" + orgId + "/events").getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/orgs/" + orgId + "/members").getStatusCode());
    }
    @Test
    public void testOrgMembershipRolesAndPermissions() throws JSONException {
        long ts = System.currentTimeMillis();
        long orgId = createOrg("Membership Org " + ts);
        long owner = createUser("Owner " + ts, "owner" + ts + "@iastate.edu", null);
        long admin = createUser("Admin " + ts, "orgadmin" + ts + "@iastate.edu", null);
        long member = createUser("Member " + ts, "orgmember" + ts + "@iastate.edu", null);

        assertEquals("OWNER", joinOrg(orgId, owner).getString("role"));
        assertEquals("MEMBER", joinOrg(orgId, admin).getString("role"));
        assertEquals("MEMBER", joinOrg(orgId, member).getString("role"));

        assertEquals(409, postJoin(orgId, owner).getStatusCode());
        assertEquals(400, RestAssured.given().contentType(ContentType.JSON).body("{}")
                .when().post("/orgs/" + orgId + "/members").getStatusCode());
        assertEquals(404, postJoin(orgId, 999999L).getStatusCode());
        assertEquals(404, postJoin(999999L, owner).getStatusCode());

        JSONArray members = getArray(RestAssured.given().when().get("/orgs/" + orgId + "/members"));
        assertEquals(3, members.length());
        assertEquals(owner, members.getJSONObject(0).getLong("userId"));
        assertEquals("Owner " + ts, members.getJSONObject(0).getString("userName"));

        // role changes: only the owner may, the owner's role is fixed, role must be ADMIN/MEMBER
        assertEquals(403, changeRole(orgId, admin, member, "ADMIN").getStatusCode());
        assertEquals(400, changeRole(orgId, owner, owner, "MEMBER").getStatusCode());
        assertEquals(400, changeRole(orgId, owner, admin, "OWNER").getStatusCode());
        assertEquals(404, changeRole(orgId, owner, 999999L, "ADMIN").getStatusCode());
        Response promote = changeRole(orgId, owner, admin, "admin");
        assertEquals(200, promote.getStatusCode());
        assertEquals("ADMIN", new JSONObject(promote.getBody().asString()).getString("role"));

        JSONArray adminOrgs = getArray(RestAssured.given().when().get("/users/" + admin + "/org-memberships"));
        assertEquals(1, adminOrgs.length());
        assertEquals(orgId, adminOrgs.getJSONObject(0).getLong("orgId"));
        assertEquals("ADMIN", adminOrgs.getJSONObject(0).getString("role"));

        assertEquals(403, removeMember(orgId, admin, member).getStatusCode());
        assertEquals(400, removeMember(orgId, owner, owner).getStatusCode());
        assertEquals(404, removeMember(orgId, 999999L, owner).getStatusCode());

        Response removed = removeMember(orgId, member, admin);
        assertEquals(200, removed.getStatusCode());
        assertEquals("Member removed", new JSONObject(removed.getBody().asString()).getString("message"));

        Response left = removeMember(orgId, admin, admin);
        assertEquals(200, left.getStatusCode());
        assertEquals("Left organization", new JSONObject(left.getBody().asString()).getString("message"));

        assertEquals(1, getArray(RestAssured.given().when().get("/orgs/" + orgId + "/members")).length());
    }
    @Test
    public void testEventRsvpFlow() throws JSONException {
        long ts = System.currentTimeMillis();
        long student = createUser("Student " + ts, "rsvpstudent" + ts + "@iastate.edu", null);
        long other = createUser("Other " + ts, "rsvpother" + ts + "@iastate.edu", null);
        long leader = createUser("Leader " + ts, "rsvpleader" + ts + "@iastate.edu", "Leader");
        long eventId = createEvent("Small Workshop " + ts, 1);

        assertEquals(404, rsvp(999999L, student).getStatusCode());
        assertEquals(404, rsvp(eventId, 999999L).getStatusCode());

        Response first = rsvp(eventId, student);
        assertEquals(200, first.getStatusCode());
        assertEquals("RSVP saved", new JSONObject(first.getBody().asString()).getString("message"));
        Response again = rsvp(eventId, student);
        assertEquals(200, again.getStatusCode());
        assertEquals("Already rsvp", new JSONObject(again.getBody().asString()).getString("message"));

        assertEquals(409, rsvp(eventId, other).getStatusCode());

        Response summaryRes = RestAssured.given().queryParam("userId", student)
                .when().get("/events/" + eventId + "/rsvp/RSVPList");
        assertEquals(200, summaryRes.getStatusCode());
        JSONObject summary = new JSONObject(summaryRes.getBody().asString());
        assertEquals(1, summary.getInt("count"));
        assertEquals(1, summary.getInt("capacity"));
        assertTrue(summary.getBoolean("going"));
        assertFalse(summary.getBoolean("cancelled"));
        assertFalse(summary.getBoolean("canViewAttendees"));

        assertEquals(403, RestAssured.given().queryParam("requesterId", student)
                .when().get("/events/" + eventId + "/rsvp").getStatusCode());
        JSONArray attendees = getArray(RestAssured.given().queryParam("requesterId", leader)
                .when().get("/events/" + eventId + "/rsvp"));
        assertEquals(1, attendees.length());
        assertEquals(student, attendees.getJSONObject(0).getLong("userId"));
        assertEquals("Student " + ts, attendees.getJSONObject(0).getString("name"));
        assertEquals(404, RestAssured.given().queryParam("requesterId", leader)
                .when().get("/events/999999/rsvp").getStatusCode());

        assertEquals(200, RestAssured.given().when().delete("/events/" + eventId + "/rsvp/" + student).getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/events/" + eventId + "/rsvp/" + student).getStatusCode());
        assertEquals(200, RestAssured.given().when().put("/events/" + eventId + "/cancel").getStatusCode());
        assertEquals(409, rsvp(eventId, other).getStatusCode());
        JSONObject afterCancel = new JSONObject(RestAssured.given().queryParam("userId", leader)
                .when().get("/events/" + eventId + "/rsvp/RSVPList").getBody().asString());
        assertTrue(afterCancel.getBoolean("cancelled"));
        assertTrue(afterCancel.getBoolean("canViewAttendees"));
        assertEquals(404, RestAssured.given().queryParam("userId", leader)
                .when().get("/events/999999/rsvp/RSVPList").getStatusCode());
    }

    @Test
    public void testDiscussionGroupManagementAndEdgeCases() throws JSONException {
        long ts = System.currentTimeMillis();
        long userId = createUser("Grouper " + ts, "grouper" + ts + "@iastate.edu", null);

        JSONObject payload = new JSONObject();
        payload.put("name", "Housing Swap " + ts);
        payload.put("description", "Original");
        Response createRes = RestAssured.given().contentType(ContentType.JSON).body(payload.toString())
                .when().post("/groups");
        assertEquals(201, createRes.getStatusCode());
        JSONObject created = new JSONObject(createRes.getBody().asString());
        long groupId = created.getLong("id");
        assertEquals("General", created.getString("category"));

        assertEquals(400, RestAssured.given().contentType(ContentType.JSON).body("{\"description\":\"x\"}")
                .when().post("/groups").getStatusCode());

        Response getRes = RestAssured.given().when().get("/groups/" + groupId);
        assertEquals(200, getRes.getStatusCode());
        assertEquals("Housing Swap " + ts, new JSONObject(getRes.getBody().asString()).getString("name"));

        JSONObject update = new JSONObject();
        update.put("name", "Housing Swap Renamed " + ts);
        update.put("description", "Updated");
        update.put("category", "Housing");
        Response updateRes = RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/groups/" + groupId);
        assertEquals(200, updateRes.getStatusCode());
        JSONObject updated = new JSONObject(updateRes.getBody().asString());
        assertEquals("Housing Swap Renamed " + ts, updated.getString("name"));
        assertEquals("Housing", updated.getString("category"));
        assertEquals("Updated", updated.getString("description"));

        assertEquals(404, RestAssured.given().when().post("/groups/999999/join/" + userId).getStatusCode());
        assertEquals(404, RestAssured.given().when().post("/groups/" + groupId + "/join/999999").getStatusCode());
        assertEquals(201, RestAssured.given().when().post("/groups/" + groupId + "/join/" + userId).getStatusCode());
        assertEquals(400, RestAssured.given().when().post("/groups/" + groupId + "/join/" + userId).getStatusCode());
        assertEquals(200, RestAssured.given().when().delete("/groups/" + groupId + "/leave/" + userId).getStatusCode());
        assertEquals(400, RestAssured.given().when().delete("/groups/" + groupId + "/leave/" + userId).getStatusCode());
        assertEquals(0, getArray(RestAssured.given().when().get("/groups/user/" + userId)).length());
        assertEquals(404, RestAssured.given().when().get("/groups/999999/members").getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/groups/999999/posts").getStatusCode());
        assertEquals(0, getArray(RestAssured.given().when().get("/chat/history/" + groupId)).length());

        assertEquals(200, RestAssured.given().when().delete("/groups/" + groupId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/groups/" + groupId).getStatusCode());
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/groups/" + groupId).getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/groups/" + groupId).getStatusCode());
    }

    @Test
    public void testDiscussionPostGetUpdateDelete() throws JSONException {
        long ts = System.currentTimeMillis();
        long authorId = createUser("Writer " + ts, "writer" + ts + "@iastate.edu", null);

        JSONObject group = new JSONObject();
        group.put("name", "Post Edit Group " + ts);
        group.put("category", "General");
        group.put("creatorId", authorId);
        long groupId = new JSONObject(RestAssured.given().contentType(ContentType.JSON).body(group.toString())
                .when().post("/groups").getBody().asString()).getLong("id");

        JSONObject post = new JSONObject();
        post.put("title", "Original Title");
        post.put("content", "Original content");
        post.put("authorId", authorId);
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(post.toString())
                .when().post("/groups/999999/posts").getStatusCode());

        Response createRes = RestAssured.given().contentType(ContentType.JSON).body(post.toString())
                .when().post("/groups/" + groupId + "/posts");
        assertEquals(201, createRes.getStatusCode());
        long postId = new JSONObject(createRes.getBody().asString()).getLong("id");

        Response getRes = RestAssured.given().when().get("/posts/" + postId);
        assertEquals(200, getRes.getStatusCode());
        JSONObject fetched = new JSONObject(getRes.getBody().asString());
        assertEquals("Original Title", fetched.getString("title"));
        assertFalse("author password must not be exposed", fetched.getJSONObject("author").has("password"));

        JSONObject update = new JSONObject();
        update.put("title", "Edited Title");
        update.put("content", "Edited content");
        Response updateRes = RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/posts/" + postId);
        assertEquals(200, updateRes.getStatusCode());
        JSONObject updated = new JSONObject(updateRes.getBody().asString());
        assertEquals("Edited Title", updated.getString("title"));
        assertEquals("Edited content", updated.getString("content"));

        assertEquals(200, RestAssured.given().when().delete("/posts/" + postId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/posts/" + postId).getStatusCode());
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(update.toString())
                .when().put("/posts/" + postId).getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/posts/" + postId).getStatusCode());
        assertEquals(0, getArray(RestAssured.given().when().get("/groups/" + groupId + "/posts")).length());
    }

    @Test
    public void testUserAndEventListsAndNotFound() throws JSONException {
        long ts = System.currentTimeMillis();
        long userId = createUser("Lister " + ts, "lister" + ts + "@iastate.edu", null);
        long eventId = createEvent("Listed Event " + ts, 30);

        assertTrue(containsId(getArray(RestAssured.given().when().get("/users")), "id", userId));
        assertTrue(containsId(getArray(RestAssured.given().when().get("/events")), "id", eventId));

        JSONObject user = new JSONObject(RestAssured.given().when().get("/users/" + userId).getBody().asString());
        assertEquals("student", user.getString("role"));
        assertEquals(0, getArray(RestAssured.given().when().get("/users/" + userId + "/org-memberships")).length());

        JSONObject anyUser = new JSONObject();
        anyUser.put("name", "Nobody");
        assertEquals(404, RestAssured.given().when().get("/users/999999").getStatusCode());
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(anyUser.toString())
                .when().put("/users/999999").getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/users/999999").getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/users/999999/org-memberships").getStatusCode());

        JSONObject anyEvent = new JSONObject();
        anyEvent.put("name", "Nothing");
        assertEquals(404, RestAssured.given().when().get("/events/999999").getStatusCode());
        assertEquals(404, RestAssured.given().contentType(ContentType.JSON).body(anyEvent.toString())
                .when().put("/events/999999").getStatusCode());
        assertEquals(404, RestAssured.given().when().put("/events/999999/cancel").getStatusCode());
        assertEquals(404, RestAssured.given().when().delete("/events/999999").getStatusCode());

        assertEquals(200, RestAssured.given().when().put("/events/" + eventId + "/cancel").getStatusCode());
        Response twice = RestAssured.given().when().put("/events/" + eventId + "/cancel");
        assertEquals(200, twice.getStatusCode());
        assertTrue(new JSONObject(twice.getBody().asString()).getBoolean("cancelled"));
    }


    @Test
    public void testAddToGoogleCalendar() throws JSONException {
        long ts = System.currentTimeMillis();
        long eventId = createEvent("Calendar Night " + ts, 30);

        Response redirect = RestAssured.given().redirects().follow(false)
                .when().get("/events/" + eventId + "/google-calendar");
        assertEquals(302, redirect.getStatusCode());
        String location = redirect.getHeader("Location");
        assertTrue(location.startsWith("https://calendar.google.com/calendar/render?action=TEMPLATE"));
        assertTrue(location.contains("&text=Calendar+Night+" + ts + "&"));
        assertTrue(location.contains("&location=Hoover+Hall&"));
        assertTrue("5 pm CST is 23:00 UTC", location.contains("&dates=20270301T230000Z/20270302T000000Z&"));

        assertEquals(200, RestAssured.given().when().put("/events/" + eventId + "/cancel").getStatusCode());
        assertTrue(RestAssured.given().redirects().follow(false).when().get("/events/" + eventId + "/google-calendar")
                .getHeader("Location").contains("&text=CANCELLED%3A+Calendar+Night+" + ts + "&"));

        assertEquals(404, RestAssured.given().redirects().follow(false)
                .when().get("/events/999999/google-calendar").getStatusCode());
    }

}

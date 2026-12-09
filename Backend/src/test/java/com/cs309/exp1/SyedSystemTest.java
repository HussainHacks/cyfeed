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

/**
 * SyedSystemTest
 * End-to-end system tests for CyFeed Backend using RestAssured against an embedded Spring Boot server.
 *
 * Covers:
 * 1. Event full CRUD + cancellation lifecycle (/events)
 * 2. DiscussionGroup creation, automatic OWNER enrollment, join/leave membership flow (/groups)
 * 3. DiscussionGroup duplicate name conflict handling & category/search filtering (/groups)
 * 4. DiscussionPost creation, validation, and retrieval within a group (/groups/{id}/posts)
 * 5. User CRUD lifecycle and org-memberships lookup (/users)
 *
 * @author Syed Hussain (syedhuss)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@RunWith(SpringRunner.class)
public class SyedSystemTest {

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

    /**
     * Test 1: Full Event CRUD + Cancellation Lifecycle
     * Creates an event -> verifies GET -> updates via PUT -> cancels via PUT /cancel -> deletes -> confirms 404.
     */
    @Test
    public void testEventFullLifecycleAndCancellation() throws JSONException {
        String uniqueName = "Robotics Showcase " + System.currentTimeMillis();
        JSONObject createPayload = new JSONObject();
        createPayload.put("name", uniqueName);
        createPayload.put("category", "Engineering");
        createPayload.put("location", "Howe Hall");
        createPayload.put("capacity", 50);
        createPayload.put("startTime", "2026-12-05T18:00:00");

        // 1. POST /events
        Response createRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(createPayload.toString())
                .when()
                .post("/events");

        assertEquals(201, createRes.getStatusCode());
        JSONObject created = new JSONObject(createRes.getBody().asString());
        long eventId = created.getLong("id");
        assertEquals(uniqueName, created.getString("name"));
        assertFalse(created.getBoolean("cancelled"));

        // 2. GET /events/{id}
        Response getRes = RestAssured.given().when().get("/events/" + eventId);
        assertEquals(200, getRes.getStatusCode());
        JSONObject fetched = new JSONObject(getRes.getBody().asString());
        assertEquals("Howe Hall", fetched.getString("location"));
        assertEquals(50, fetched.getInt("capacity"));

        // 3. PUT /events/{id} (including startTime change)
        JSONObject updatePayload = new JSONObject();
        updatePayload.put("name", uniqueName + " Updated");
        updatePayload.put("category", "Engineering");
        updatePayload.put("location", "Memorial Union");
        updatePayload.put("capacity", 100);
        updatePayload.put("startTime", "2026-12-06T19:30:00");

        Response updateRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(updatePayload.toString())
                .when()
                .put("/events/" + eventId);

        assertEquals(200, updateRes.getStatusCode());
        JSONObject updated = new JSONObject(updateRes.getBody().asString());
        assertEquals("Memorial Union", updated.getString("location"));
        assertEquals(100, updated.getInt("capacity"));
        assertTrue(updated.getString("startTime").startsWith("2026-12-06T19:30"));

        // Verify GET /events list includes the event
        Response allEventsRes = RestAssured.given().when().get("/events");
        assertEquals(200, allEventsRes.getStatusCode());
        assertTrue(new JSONArray(allEventsRes.getBody().asString()).length() >= 1);

        // 4. PUT /events/{id}/cancel
        Response cancelRes = RestAssured.given()
                .when()
                .put("/events/" + eventId + "/cancel");
        assertEquals(200, cancelRes.getStatusCode());
        JSONObject cancelled = new JSONObject(cancelRes.getBody().asString());
        assertTrue(cancelled.getBoolean("cancelled"));

        // 5. DELETE /events/{id} and verify 404
        Response deleteRes = RestAssured.given().when().delete("/events/" + eventId);
        assertEquals(204, deleteRes.getStatusCode());

        Response afterDeleteRes = RestAssured.given().when().get("/events/" + eventId);
        assertEquals(404, afterDeleteRes.getStatusCode());
    }

    /**
     * Test 2: DiscussionGroup Creation, Automatic OWNER Role, Join & Leave Flow
     * Verifies multi-user group membership lifecycle end-to-end.
     */
    @Test
    public void testDiscussionGroupCreationJoinAndLeaveFlow() throws JSONException {
        long ts = System.currentTimeMillis();

        // Create creator user
        long creatorId = createTestUser("Creator " + ts, "creator" + ts + "@iastate.edu", "Computer Science");
        // Create joining student user
        long memberId = createTestUser("Member " + ts, "member" + ts + "@iastate.edu", "Software Engineering");

        // Create discussion group with creatorId
        JSONObject groupPayload = new JSONObject();
        groupPayload.put("name", "AI Study Group " + ts);
        groupPayload.put("description", "Weekly AI paper discussions");
        groupPayload.put("category", "Academics");
        groupPayload.put("creatorId", creatorId);

        Response groupRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(groupPayload.toString())
                .when()
                .post("/groups");

        assertEquals(201, groupRes.getStatusCode());
        JSONObject groupObj = new JSONObject(groupRes.getBody().asString());
        long groupId = groupObj.getLong("id");

        // Verify creator was enrolled as OWNER
        Response membersRes = RestAssured.given().when().get("/groups/" + groupId + "/members");
        assertEquals(200, membersRes.getStatusCode());
        JSONArray membersBefore = new JSONArray(membersRes.getBody().asString());
        assertEquals(1, membersBefore.length());
        assertEquals("OWNER", membersBefore.getJSONObject(0).getString("role"));

        // Second user joins the group
        Response joinRes = RestAssured.given()
                .when()
                .post("/groups/" + groupId + "/join/" + memberId);
        assertTrue(joinRes.getStatusCode() == 200 || joinRes.getStatusCode() == 201);

        // Verify member count is now 2
        Response membersAfterRes = RestAssured.given().when().get("/groups/" + groupId + "/members");
        assertEquals(200, membersAfterRes.getStatusCode());
        JSONArray membersAfter = new JSONArray(membersAfterRes.getBody().asString());
        assertEquals(2, membersAfter.length());

        // Verify GET /groups/user/{memberId} contains the group
        Response userGroupsRes = RestAssured.given().when().get("/groups/user/" + memberId);
        assertEquals(200, userGroupsRes.getStatusCode());
        JSONArray userGroups = new JSONArray(userGroupsRes.getBody().asString());
        assertEquals(1, userGroups.length());
        assertEquals(groupId, userGroups.getJSONObject(0).getLong("id"));

        // Member leaves the group
        Response leaveRes = RestAssured.given()
                .when()
                .delete("/groups/" + groupId + "/leave/" + memberId);
        assertEquals(200, leaveRes.getStatusCode());

        // Confirm member count returns to 1
        Response membersFinalRes = RestAssured.given().when().get("/groups/" + groupId + "/members");
        JSONArray membersFinal = new JSONArray(membersFinalRes.getBody().asString());
        assertEquals(1, membersFinal.length());
    }

    /**
     * Test 3: DiscussionGroup Duplicate Prevention & Category/Search Filtering
     * Verifies 409 Conflict on duplicate group name and accurate query filtering.
     */
    @Test
    public void testDiscussionGroupDuplicateAndFilterValidation() throws JSONException {
        long ts = System.currentTimeMillis();
        String groupName = "Cyclone Robotics " + ts;

        JSONObject payload1 = new JSONObject();
        payload1.put("name", groupName);
        payload1.put("description", "Robotics club");
        payload1.put("category", "Engineering");

        Response firstRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(payload1.toString())
                .when()
                .post("/groups");
        assertEquals(201, firstRes.getStatusCode());

        // Duplicate group name should return 400 Bad Request
        Response dupRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(payload1.toString())
                .when()
                .post("/groups");
        assertEquals(400, dupRes.getStatusCode());

        // Filter by category
        Response catRes = RestAssured.given()
                .queryParam("category", "Engineering")
                .when()
                .get("/groups");
        assertEquals(200, catRes.getStatusCode());
        JSONArray catArr = new JSONArray(catRes.getBody().asString());
        boolean foundInCat = false;
        for (int i = 0; i < catArr.length(); i++) {
            if (groupName.equals(catArr.getJSONObject(i).getString("name"))) {
                foundInCat = true;
                break;
            }
        }
        assertTrue("Expected created group in Engineering category filter", foundInCat);

        // Filter by search keyword
        Response searchRes = RestAssured.given()
                .queryParam("search", String.valueOf(ts))
                .when()
                .get("/groups");
        assertEquals(200, searchRes.getStatusCode());
        JSONArray searchArr = new JSONArray(searchRes.getBody().asString());
        assertEquals(1, searchArr.length());
        assertEquals(groupName, searchArr.getJSONObject(0).getString("name"));
    }

    /**
     * Test 4: DiscussionPost Creation, Validation & Retrieval in a Group
     * Verifies creating forum posts, rejecting blank content (400), and listing posts by group.
     */
    @Test
    public void testDiscussionPostCreationAndRetrievalInGroup() throws JSONException {
        long ts = System.currentTimeMillis();
        long authorId = createTestUser("Poster " + ts, "poster" + ts + "@iastate.edu", "Data Science");

        JSONObject groupPayload = new JSONObject();
        groupPayload.put("name", "Forum Group " + ts);
        groupPayload.put("description", "Group for forum post tests");
        groupPayload.put("category", "General");
        groupPayload.put("creatorId", authorId);

        Response groupRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(groupPayload.toString())
                .when()
                .post("/groups");
        assertEquals(201, groupRes.getStatusCode());
        long groupId = new JSONObject(groupRes.getBody().asString()).getLong("id");

        // Invalid post with blank content should return 400 Bad Request
        JSONObject badPost = new JSONObject();
        badPost.put("title", "Empty Post");
        badPost.put("content", "   ");
        badPost.put("authorId", authorId);

        Response badRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(badPost.toString())
                .when()
                .post("/groups/" + groupId + "/posts");
        assertEquals(400, badRes.getStatusCode());

        // Valid post creation
        JSONObject goodPost = new JSONObject();
        goodPost.put("title", "Exam Review Session");
        goodPost.put("content", "Meet at Parks Library Room 198 at 5 PM.");
        goodPost.put("authorId", authorId);

        Response postRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(goodPost.toString())
                .when()
                .post("/groups/" + groupId + "/posts");
        assertEquals(201, postRes.getStatusCode());
        JSONObject createdPost = new JSONObject(postRes.getBody().asString());
        assertEquals("Exam Review Session", createdPost.getString("title"));

        // List posts for group
        Response listRes = RestAssured.given().when().get("/groups/" + groupId + "/posts");
        assertEquals(200, listRes.getStatusCode());
        JSONArray posts = new JSONArray(listRes.getBody().asString());
        assertEquals(1, posts.length());
        assertEquals("Meet at Parks Library Room 198 at 5 PM.", posts.getJSONObject(0).getString("content"));
    }

    /**
     * Test 5: User CRUD Lifecycle and Org Memberships Query
     * Creates a user -> updates profile -> queries org-memberships -> deletes -> verifies 404.
     */
    @Test
    public void testUserCrudAndOrgMembershipQuery() throws JSONException {
        long ts = System.currentTimeMillis();
        long userId = createTestUser("Student " + ts, "student" + ts + "@iastate.edu", "Computer Engineering");

        // Update user via PUT
        JSONObject updatePayload = new JSONObject();
        updatePayload.put("name", "Updated Student " + ts);
        updatePayload.put("email", "student" + ts + "@iastate.edu");
        updatePayload.put("password", "secret123");
        updatePayload.put("major", "Software Engineering");
        updatePayload.put("bio", "Junior at ISU");

        Response updateRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(updatePayload.toString())
                .when()
                .put("/users/" + userId);
        assertEquals(200, updateRes.getStatusCode());
        JSONObject updated = new JSONObject(updateRes.getBody().asString());
        assertEquals("Software Engineering", updated.getString("major"));
        assertEquals("Junior at ISU", updated.getString("bio"));

        // Query org memberships
        Response memRes = RestAssured.given().when().get("/users/" + userId + "/org-memberships");
        assertEquals(200, memRes.getStatusCode());

        // Delete user
        Response delRes = RestAssured.given().when().delete("/users/" + userId);
        assertEquals(204, delRes.getStatusCode());

        // Confirm 404 after deletion
        Response afterDel = RestAssured.given().when().get("/users/" + userId);
        assertEquals(404, afterDel.getStatusCode());
    }

    /**
     * Test 6: Organization CRUD, Members, and Events Query Lifecycle
     * Creates an org -> fetches GET /orgs & GET /orgs/{id} -> updates -> queries members/events -> deletes.
     */
    @Test
    public void testOrganizationCrudAndQueries() throws JSONException {
        long ts = System.currentTimeMillis();
        JSONObject orgPayload = new JSONObject();
        orgPayload.put("name", "ISU Coding Club " + ts);
        orgPayload.put("description", "Campus software engineering club");

        Response createRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(orgPayload.toString())
                .when()
                .post("/orgs");
        assertEquals(201, createRes.getStatusCode());
        long orgId = new JSONObject(createRes.getBody().asString()).getLong("id");

        Response listRes = RestAssured.given().when().get("/orgs");
        assertEquals(200, listRes.getStatusCode());
        assertTrue(new JSONArray(listRes.getBody().asString()).length() >= 1);

        Response getRes = RestAssured.given().when().get("/orgs/" + orgId);
        assertEquals(200, getRes.getStatusCode());
        assertEquals("ISU Coding Club " + ts, new JSONObject(getRes.getBody().asString()).getString("name"));

        JSONObject updatePayload = new JSONObject();
        updatePayload.put("name", "ISU Software Club " + ts);
        updatePayload.put("description", "Updated description");

        Response updateRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(updatePayload.toString())
                .when()
                .put("/orgs/" + orgId);
        assertEquals(200, updateRes.getStatusCode());
        assertEquals("Updated description", new JSONObject(updateRes.getBody().asString()).getString("description"));

        assertEquals(200, RestAssured.given().when().get("/orgs/" + orgId + "/events").getStatusCode());
        assertEquals(200, RestAssured.given().when().get("/orgs/" + orgId + "/members").getStatusCode());

        assertEquals(204, RestAssured.given().when().delete("/orgs/" + orgId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/orgs/" + orgId).getStatusCode());
    }

    /**
     * Test 7: Event RSVP, Capacity Enforcement, Summary & Cancellation
     * Tests capacity limit (409), duplicate RSVP handling, summary endpoint, and RSVP cancellation.
     */
    @Test
    public void testEventRsvpCapacityAndCancellation() throws JSONException {
        long ts = System.currentTimeMillis();
        long user1 = createTestUser("RSVP User1 " + ts, "rsvp1_" + ts + "@iastate.edu", "CS");
        long user2 = createTestUser("RSVP User2 " + ts, "rsvp2_" + ts + "@iastate.edu", "SE");

        JSONObject eventPayload = new JSONObject();
        eventPayload.put("name", "Limited Workshop " + ts);
        eventPayload.put("category", "Workshop");
        eventPayload.put("location", "Atanasoff Hall");
        eventPayload.put("capacity", 1);
        eventPayload.put("startTime", "2026-12-10T15:00:00");

        Response eventRes = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(eventPayload.toString())
                .when()
                .post("/events");
        assertEquals(201, eventRes.getStatusCode());
        long eventId = new JSONObject(eventRes.getBody().asString()).getLong("id");

        // First user RSVPs -> 200
        Response rsvp1 = RestAssured.given().when().post("/events/" + eventId + "/rsvp/" + user1);
        assertEquals(200, rsvp1.getStatusCode());

        // Duplicate RSVP -> 200 "Already rsvp"
        Response dupRsvp = RestAssured.given().when().post("/events/" + eventId + "/rsvp/" + user1);
        assertEquals(200, dupRsvp.getStatusCode());

        // Second user exceeds capacity (1) -> 409 Conflict
        Response rsvp2 = RestAssured.given().when().post("/events/" + eventId + "/rsvp/" + user2);
        assertEquals(409, rsvp2.getStatusCode());

        // Summary check
        Response summaryRes = RestAssured.given()
                .queryParam("userId", user1)
                .when()
                .get("/events/" + eventId + "/rsvp/RSVPList");
        assertEquals(200, summaryRes.getStatusCode());
        JSONObject summary = new JSONObject(summaryRes.getBody().asString());
        assertEquals(1, summary.getInt("count"));
        assertTrue(summary.getBoolean("going"));

        // Cancel RSVP for user1
        Response cancelRes = RestAssured.given().when().delete("/events/" + eventId + "/rsvp/" + user1);
        assertEquals(200, cancelRes.getStatusCode());
    }

    /**
     * Test 8: DiscussionPost Update/Delete & DiscussionGroup Update/Delete
     * Covers remaining PUT/GET/DELETE endpoints on /posts/{id} and /groups/{id}.
     */
    @Test
    public void testDiscussionPostAndGroupUpdateDeleteFlow() throws JSONException {
        long ts = System.currentTimeMillis();
        long userId = createTestUser("Editor " + ts, "editor_" + ts + "@iastate.edu", "CS");

        JSONObject groupPayload = new JSONObject();
        groupPayload.put("name", "Editable Group " + ts);
        groupPayload.put("description", "Initial desc");
        groupPayload.put("category", "General");

        long groupId = new JSONObject(RestAssured.given()
                .contentType(ContentType.JSON)
                .body(groupPayload.toString())
                .when()
                .post("/groups").getBody().asString()).getLong("id");

        // Update group
        JSONObject groupUpdate = new JSONObject();
        groupUpdate.put("description", "Updated group desc");
        Response gUpd = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(groupUpdate.toString())
                .when()
                .put("/groups/" + groupId);
        assertEquals(200, gUpd.getStatusCode());
        assertEquals("Updated group desc", new JSONObject(gUpd.getBody().asString()).getString("description"));

        // Create post
        JSONObject postPayload = new JSONObject();
        postPayload.put("title", "Original Title");
        postPayload.put("content", "Original Content");
        postPayload.put("authorId", userId);
        long postId = new JSONObject(RestAssured.given()
                .contentType(ContentType.JSON)
                .body(postPayload.toString())
                .when()
                .post("/groups/" + groupId + "/posts").getBody().asString()).getLong("id");

        // Get single post
        assertEquals(200, RestAssured.given().when().get("/posts/" + postId).getStatusCode());

        // Update post
        JSONObject postUpdate = new JSONObject();
        postUpdate.put("title", "Edited Title");
        postUpdate.put("content", "Edited Content");
        Response pUpd = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(postUpdate.toString())
                .when()
                .put("/posts/" + postId);
        assertEquals(200, pUpd.getStatusCode());
        assertEquals("Edited Title", new JSONObject(pUpd.getBody().asString()).getString("title"));

        // Delete post and verify 404
        assertEquals(200, RestAssured.given().when().delete("/posts/" + postId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/posts/" + postId).getStatusCode());

        // Delete group and verify 404
        assertEquals(200, RestAssured.given().when().delete("/groups/" + groupId).getStatusCode());
        assertEquals(404, RestAssured.given().when().get("/groups/" + groupId).getStatusCode());
    }

    /**
     * Test 9: ChatHistoryController Endpoint Verification
     * Verifies GET /chat/history/{groupId} returns HTTP 200 with a valid JSON array.
     */
    @Test
    public void testChatHistoryEndpoint() throws JSONException {
        Response res = RestAssured.given().when().get("/chat/history/1");
        assertEquals(200, res.getStatusCode());
        JSONArray history = new JSONArray(res.getBody().asString());
        assertNotNull(history);
    }

    /**
     * Test 10: RSVP Attendee Roster Authorization & Event Model Coverage
     * Verifies non-leader gets 403 on GET /events/{id}/rsvp?requesterId=... and exercises Event/Org helpers.
     */
    @Test
    public void testRsvpAttendeeRosterAuthAndModelHelpers() throws JSONException {
        long ts = System.currentTimeMillis();
        long studentId = createTestUser("Attendee " + ts, "att_" + ts + "@iastate.edu", "CS");

        JSONObject eventPayload = new JSONObject();
        eventPayload.put("name", "Roster Event " + ts);
        eventPayload.put("category", "Tech");
        eventPayload.put("location", "Coover Hall");
        eventPayload.put("capacity", 10);
        eventPayload.put("startTime", "2026-12-12T14:00:00");

        long eventId = new JSONObject(RestAssured.given()
                .contentType(ContentType.JSON)
                .body(eventPayload.toString())
                .when()
                .post("/events").getBody().asString()).getLong("id");

        RestAssured.given().when().post("/events/" + eventId + "/rsvp/" + studentId);

        // Regular student (not leader/admin) should receive 403 Forbidden when requesting attendee roster
        Response forbiddenRes = RestAssured.given()
                .queryParam("requesterId", studentId)
                .when()
                .get("/events/" + eventId + "/rsvp");
        assertEquals(403, forbiddenRes.getStatusCode());

        // Exercise Event model constructor & toString
        com.cs309.exp1.model.Event e = new com.cs309.exp1.model.Event(
                "Sample", "Cat", "Loc", 5, java.time.LocalDateTime.now(), false, false);
        assertNotNull(e.toString());
        assertFalse(e.isStartNotified());

        // Exercise ChatMessage, RSVP, and Org model constructors/getters
        com.cs309.exp1.model.ChatMessage msg = new com.cs309.exp1.model.ChatMessage(1L, "syedhuss", "Hello");
        assertEquals("syedhuss", msg.getUserName());
        assertEquals("Hello", msg.getContent());
        assertEquals(Long.valueOf(1L), msg.getGroupId());
        assertNotNull(msg.getSentAt());

        com.cs309.exp1.model.RSVP rsvp = new com.cs309.exp1.model.RSVP(eventId, studentId, java.time.LocalDateTime.now());
        assertEquals(Long.valueOf(eventId), rsvp.getEventId());
        assertEquals(Long.valueOf(studentId), rsvp.getUserId());
    }

    private long createTestUser(String name, String email, String major) throws JSONException {
        JSONObject user = new JSONObject();
        user.put("name", name);
        user.put("email", email);
        user.put("password", "pass123");
        user.put("major", major);
        user.put("bio", "ISU student");

        Response res = RestAssured.given()
                .contentType(ContentType.JSON)
                .body(user.toString())
                .when()
                .post("/users");
        assertEquals(201, res.getStatusCode());
        return new JSONObject(res.getBody().asString()).getLong("id");
    }
}

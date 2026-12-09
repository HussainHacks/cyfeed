package com.example.androidexample;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;
import androidx.test.platform.app.InstrumentationRegistry;
import org.hamcrest.Matcher;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.net.*;
import java.io.*;
import java.util.Locale;

/** Real UI/Volley/server/storage workflows; starts at the signed-in Home boundary.
 * No mocked responses or server mutations. The selected local bookmark is restored afterward.
 */
@RunWith(AndroidJUnit4.class) @LargeTest
public class ParamSystemTest {
    private ActivityScenario<HomeActivity> home;
    private Context context;
    private JSONObject event;
    private SavedEventsStore bookmarks;
    private boolean original;
    private int userId;

    @Before public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        userId = Integer.parseInt(InstrumentationRegistry.getArguments().getString("paramUserId", "1"));
        new JSONObject(get("/users/" + userId));
        JSONArray events = new JSONArray(get("/events"));
        for (int i=0; i<events.length(); i++) {
            JSONObject e=events.getJSONObject(i);
            if (e.optLong("id")>0 && !e.optString("name").trim().isEmpty() && !e.optString("category").trim().isEmpty()) { event=e; break; }
        }
        assertNotNull("A real named, categorized event is required", event);
        bookmarks=new SavedEventsStore(context,userId);
        original=bookmarks.isSaved(event.getLong("id"));
        openHome();
    }
    @After public void tearDown() throws Exception {
        if(home!=null) home.close();
        if(bookmarks!=null && event!=null) bookmarks.setSaved(event.getLong("id"),original);
    }
    private void openHome() {
        home=ActivityScenario.launch(new Intent(context,HomeActivity.class).putExtra("userId",userId));
        await(withId(R.id.events_status_text),withText(startsWith("Showing ")));
    }
    private Matcher<View> title() throws Exception {
        return allOf(withText(event.getString("name")),isDescendantOfA(withId(R.id.events_container)));
    }
    private void search(String q) {
        onView(withId(R.id.event_search)).perform(scrollTo(),replaceText(q),closeSoftKeyboard());
    }
    @Test public void searchNormalizesQuery_andClearRecoversFromNoResults() throws Exception {
        search("  "+event.getString("name").toUpperCase(Locale.ROOT)+"  ");
        onView(title()).check(matches(withText(event.getString("name"))));
        search("param-missing-event-"+System.nanoTime());
        onView(withId(R.id.events_container)).check(matches(hasChildCount(0)));
        onView(withId(R.id.events_status_text)).check(matches(withText(startsWith("No events match."))));
        onView(withId(R.id.clear_event_filters)).perform(scrollTo(),click());
        onView(title()).check(matches(withText(event.getString("name"))));
        onView(withId(R.id.event_search)).check(matches(withText("")));
    }
    @Test public void categoryCombinesWithSearch_andSurvivesRecreation() throws Exception {
        String category=event.getString("category").trim();
        onView(withId(R.id.event_category_filter)).perform(scrollTo(),click());
        onData(allOf(is(instanceOf(String.class)),is(category))).perform(click());
        search(event.getString("name"));
        onView(title()).check(matches(withText(event.getString("name"))));
        search("param-no-match-"+System.nanoTime());
        onView(withId(R.id.events_container)).check(matches(hasChildCount(0)));
        search(event.getString("name"));
        home.recreate();
        await(withId(R.id.events_status_text),withText(startsWith("Showing ")));
        onView(withId(R.id.event_search)).check(matches(withText(event.getString("name"))));
        onView(withId(R.id.event_category_filter)).check(matches(withSpinnerText(category)));
        onView(title()).check(matches(withText(event.getString("name"))));
    }
    @Test public void savedEventSurvivesRelaunch_andUnsaveRemovesFilteredCard() throws Exception {
        bookmarks.setSaved(event.getLong("id"),false);
        home.recreate();
        await(withId(R.id.events_status_text),withText(startsWith("Showing ")));
        search(event.getString("name"));
        onView(withContentDescription("Save "+event.getString("name"))).perform(scrollTo(),click());
        home.close(); openHome();
        search(event.getString("name"));
        onView(withId(R.id.saved_events_only)).perform(scrollTo(),click());
        onView(title()).check(matches(withText(event.getString("name"))));
        onView(withContentDescription("Unsave "+event.getString("name"))).perform(scrollTo(),click());
        onView(title()).check(doesNotExist());
        assertFalse(new SavedEventsStore(context,userId).isSaved(event.getLong("id")));
    }
    @Test public void detailsAndRsvpDisplayCorrectServerEventAndAttendance() throws Exception {
        JSONObject expected=new JSONObject(get("/events/"+event.getLong("id")+"/rsvp/RSVPList?userId="+userId));
        search(event.getString("name"));
        onView(withText("View details  ›")).perform(scrollTo(),click());
        await(allOf(withText(event.getString("name")),isAssignableFrom(android.widget.EditText.class)),withText(event.getString("name")));
        onView(withText("Attendance & my RSVP")).perform(scrollTo(),click());
        String availability=expected.getInt("capacity")==0 ? "Open capacity" : Math.max(0L,expected.getInt("capacity")-expected.getLong("count"))+" spots available";
        String summary=expected.getLong("count")+" attending · "+availability+"\n"+(expected.getBoolean("going")?"You are attending":"You have not RSVPed")+(expected.getBoolean("cancelled")?"\nEvent canceled":"");
        await(withText(summary),withText(summary));
        boolean canJoin=!expected.getBoolean("going") && !expected.getBoolean("cancelled") && (expected.getInt("capacity")==0 || expected.getLong("count")<expected.getInt("capacity"));
        onView(withText("RSVP: I'm going")).check(matches(canJoin?isEnabled():not(isEnabled())));
        onView(withText("Cancel my RSVP")).check(matches(expected.getBoolean("going")?isEnabled():not(isEnabled())));
        onView(withText("Refresh attendance")).perform(scrollTo(),click());
        await(withText(summary),withText(summary));
    }
    private void await(Matcher<View> target,Matcher<View> assertion) {
        long end=SystemClock.uptimeMillis()+20000;
        while(true) {
            try { onView(target).check(matches(assertion)); return; }
            catch(AssertionError|RuntimeException e) { if(SystemClock.uptimeMillis()>=end) throw e; SystemClock.sleep(200); }
        }
    }
    private String get(String path) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(BackendConfig.BASE_URL+path).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(10000);
        try {
            assertEquals("Real fixture GET failed: "+path,200,c.getResponseCode());
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
                return out.toString("UTF-8");
            }
        } finally {c.disconnect();}
    }
}

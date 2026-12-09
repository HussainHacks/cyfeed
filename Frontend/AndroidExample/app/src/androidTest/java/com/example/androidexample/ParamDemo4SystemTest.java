package com.example.androidexample;

import android.content.*;
import android.os.SystemClock;
import android.view.View;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;
import org.hamcrest.Matcher;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import java.net.*;
import java.io.*;
import java.util.*;

/** End-to-end regression tests using owned temporary records, never another user's data.
 * No recipient address is configured: coverage runs cannot send real email.
 */
@RunWith(AndroidJUnit4.class)
public class ParamDemo4SystemTest {
    Context context;
    int user;
    String prefix;
    String secret;
    final List<Long> groups=new ArrayList<>();
    final List<Long> extraUsers=new ArrayList<>();
    final List<Long> events=new ArrayList<>();
    final List<Long> orgs=new ArrayList<>();
    ActivityScenario<?> screen;
    @Before public void setup() throws Exception {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        prefix="Param D4 "+System.nanoTime();
        secret=UUID.randomUUID().toString();
        user=request("POST","/users",new JSONObject().put("name",prefix).put("password",secret).put("role","Admin")).getInt("id");
    }
    @After public void cleanup() throws Exception {
        if(screen!=null)screen.close();
        for(long id:events){requestIfPresent("DELETE","/events/"+id+"/rsvp/"+user);requestIfPresent("DELETE","/events/"+id);}
        for(long id:groups){
            JSONArray posts=request("GET","/groups/"+id+"/posts",null).getJSONArray("rows");
            for(int i=0;i<posts.length();i++)requestIfPresent("DELETE","/posts/"+posts.getJSONObject(i).getLong("id"));
            JSONArray members=request("GET","/groups/"+id+"/members",null).getJSONArray("rows");
            for(int i=0;i<members.length();i++){
                JSONObject m=members.getJSONObject(i);long member=m.optLong("userId",m.optJSONObject("user")==null?-1:m.getJSONObject("user").optLong("id"));
                if(member==user)requestIfPresent("DELETE","/groups/"+id+"/leave/"+user);
            }
            requestIfPresent("DELETE","/groups/"+id);
        }
        for(long id:orgs)requestIfPresent("DELETE","/orgs/"+id);
        JSONArray remainingGroups=request("GET","/groups/user/"+user,null).getJSONArray("rows");
        for(int i=0;i<remainingGroups.length();i++)requestIfPresent("DELETE","/groups/"+remainingGroups.getJSONObject(i).getLong("id")+"/leave/"+user);
        for(long id:extraUsers)requestIfPresent("DELETE","/users/"+id);
        requestIfPresent("DELETE","/users/"+user);
    }
    long event(String suffix,String start,String end) throws Exception {
        long id=request("POST","/events",new JSONObject().put("name",prefix+suffix).put("category","Regression Test").put("location","Test only").put("capacity",10).put("startTime",start==null?JSONObject.NULL:start).put("endTime",end==null?JSONObject.NULL:end)).getLong("id");events.add(id);return id;
    }
    void launch(Class<?> cls,long id){
        if(screen!=null)screen.close();
        Intent i=new Intent(context,cls).putExtra("userId",user).putExtra(HomeActivity.EXTRA_EVENT_ID,id).putExtra("details",true);
        screen=ActivityScenario.launch(i);
    }
    void tap(String text){onView(withText(text)).perform(scrollTo(),click());}
    void waitFor(Matcher<View> target,Matcher<View> expected){
        long until=SystemClock.uptimeMillis()+20000;
        while(true)try{onView(target).check(matches(expected));return;}catch(AssertionError|RuntimeException e){if(SystemClock.uptimeMillis()>until)throw e;SystemClock.sleep(250);}
    }
    void seen(String text){waitFor(isRoot(),hasDescendant(withText(containsString(text))));}
    JSONObject summary(long id)throws Exception{return request("GET","/events/"+id+"/rsvp/RSVPList?userId="+user,null);}
    @Test public void registrationPreferencesConflictAndCancellation_roundTrip() throws Exception {
        long a=event(" A","2026-12-20T10:00:00","2026-12-20T11:00:00");
        long b=event(" B","2026-12-20T10:30:00","2026-12-20T11:30:00");
        long c=event(" C","2026-12-20T11:00:00","2026-12-20T12:00:00");
        launch(EventRsvpActivity.class,a);seen("You have not RSVPed");tap("RSVP: I'm going");seen("No overlaps were found");
        onView(withText("Register")).perform(click());seen("You're registered");
        assertTrue(summary(a).getBoolean("going"));
        onView(isAssignableFrom(CheckBox.class)).perform(scrollTo(),click());
        seen("Email reminder turned off");assertFalse(summary(a).getBoolean("reminderEnabled"));
        onView(isAssignableFrom(CheckBox.class)).perform(scrollTo(),click());seen("Update your profile email");assertTrue(summary(a).getBoolean("reminderEnabled"));
        launch(EventRsvpActivity.class,b);seen("You have not RSVPed");tap("RSVP: I'm going");seen("Schedule conflict");seen(prefix+" A");
        onView(withText("Go back")).perform(click());assertFalse(summary(b).getBoolean("going"));
        launch(EventRsvpActivity.class,c);seen("You have not RSVPed");tap("RSVP: I'm going");seen("No overlaps were found");onView(withText("Go back")).perform(click());
        launch(EventRsvpActivity.class,a);seen("You're registered");tap("Cancel my RSVP");onView(withText("Cancel RSVP")).perform(click());seen("You have not RSVPed");assertFalse(summary(a).getBoolean("going"));
    }
    @Test public void calendarFiltersRecreationAndRsvpNavigation() throws Exception {
        long a=event(" Calendar","2026-12-20T10:00:00","2026-12-20T11:00:00");
        long b=event(" Unknown",null,null);
        request("POST","/events/"+a+"/rsvp/"+user,null);request("POST","/events/"+b+"/rsvp/"+user,null);
        launch(MyScheduleActivity.class,-1);seen("2 registrations");tap("Show all registrations");seen(prefix+" Calendar");seen(prefix+" Unknown");
        onView(withContentDescription("Filter registered events")).perform(scrollTo(),click());
        onData(is("Incomplete times")).perform(click());onView(withText(prefix+" Calendar")).check(doesNotExist());seen(prefix+" Unknown");
        screen.recreate();seen(prefix+" Unknown");onView(withContentDescription("Filter registered events")).check(matches(withSpinnerText("Incomplete times")));
        tap("Show all registrations");tap("Refresh my schedule");seen(prefix+" Calendar");
        Matcher<View> details=allOf(withText("View event details"),isDescendantOfA(allOf(isAssignableFrom(com.google.android.material.card.MaterialCardView.class),hasDescendant(withText(prefix+" Calendar")))));
        for(int attempt=0;attempt<6;attempt++){
            try{onView(details).check(matches(isDisplayed()));break;}
            catch(AssertionError|RuntimeException notVisible){onView(isAssignableFrom(ScrollView.class)).perform(swipeUp());}
        }
        onView(details).perform(click());
        seen("Campus event details");seen(prefix+" Calendar");
    }
    @Test public void incompleteRegistrationWarningsAndManagerAttendees() throws Exception {
        long a=event(" Untimed",null,null);launch(EventRsvpActivity.class,a);seen("You have not RSVPed");tap("RSVP: I'm going");seen("Some event times are incomplete");
        onView(withText("Register")).perform(click());seen("You're registered");tap("View attendees");seen(prefix);onView(withHint("Search attendee names")).perform(replaceText("no-match"),closeSoftKeyboard());seen("Showing 0 of 1");onView(withText("Close")).perform(click());
        tap("Refresh attendance");seen("You're registered");assertTrue(summary(a).getBoolean("going"));
    }
    @Test public void notificationsReceiveRealWebSocketAndPreserveFilters() throws Exception {
        launch(EventNotificationsActivity.class,-1);seen("Connected · listening");
        long a=event(" Notification","2026-12-20T10:00:00","2026-12-20T11:00:00");seen(prefix+" Notification");
        onView(withContentDescription("Search received messages")).perform(scrollTo(),replaceText("no-match"),closeSoftKeyboard());seen("No matching updates");
        onView(withContentDescription("Search received messages")).perform(replaceText(prefix),closeSoftKeyboard());
        onView(withContentDescription("Filter notification type")).perform(scrollTo(),click());onData(is("New events")).perform(click());seen(prefix+" Notification");
        screen.recreate();seen(prefix+" Notification");onView(withContentDescription("Search received messages")).check(matches(withText(prefix)));
        tap("Reconnect");seen("Connected · listening");
        tap("Clear this session’s messages");onView(withText("Clear")).perform(click());seen("Your updates start here");
    }
    @Test public void organizationsSearchMembershipFiltersAndOwnerProtection() throws Exception {
        long id=request("POST","/orgs",new JSONObject().put("name",prefix+" Org").put("description","Temporary regression organization")).getLong("id");orgs.add(id);
        launch(OrganizationMembershipActivity.class,-1);seen("Showing ");
        onView(withContentDescription("Search organizations")).perform(scrollTo(),replaceText(prefix),closeSoftKeyboard());seen(prefix+" Org");
        onView(withText("My organizations only")).perform(scrollTo(),click());seen("No matches yet");onView(withText("My organizations only")).perform(click());
        onView(withContentDescription("View "+prefix+" Org and its members")).perform(scrollTo(),click());seen("Not a member");tap("Join organization");seen("Your role: OWNER");
        tap("Membership details");seen("Role: OWNER");onView(withText("OK")).perform(click());
        onView(withContentDescription("Search members by name")).perform(scrollTo(),replaceText("missing"),closeSoftKeyboard());seen("No matches yet");
        onView(withContentDescription("Search members by name")).perform(replaceText(""),closeSoftKeyboard());
        onView(withText("Organizers only")).perform(scrollTo(),click());seen("Your role: OWNER");
        screen.recreate();seen("Your role: OWNER");assertTrue(request("GET","/orgs/"+id+"/members",null).getJSONArray("rows").length()==1);
    }
    @Test public void eventEditorValidatesPersistsDraftUpdatesAndCancels() throws Exception {
        long a=event(" Editor","2026-12-20T10:00:00","2026-12-20T11:00:00");
        launch(EventEditorActivity.class,a);seen(prefix+" Editor");tap("Edit event");
        onView(withHint("Capacity (0 for open attendance)")).perform(scrollTo(),replaceText(""),closeSoftKeyboard());tap("Save changes");seen("Enter a valid whole-number capacity");
        onView(withHint("Capacity (0 for open attendance)")).perform(scrollTo(),replaceText("12"),closeSoftKeyboard());
        onView(withHint("Event name")).perform(scrollTo(),replaceText(prefix+" Revised"),closeSoftKeyboard());
        screen.recreate();seen(prefix+" Revised");tap("Save changes");
        long until=SystemClock.uptimeMillis()+15000;
        while(!request("GET","/events/"+a,null).getString("name").equals(prefix+" Revised")) {assertTrue(SystemClock.uptimeMillis()<until);SystemClock.sleep(250);}
        launch(EventEditorActivity.class,a);seen(prefix+" Revised");tap("Cancel event (keep record)");onView(withText("Cancel event")).perform(click());seen("Event canceled. The event record is preserved.");
        assertTrue(request("GET","/events/"+a,null).getBoolean("cancelled"));
        tap("Delete event");onView(withText("Cancel")).perform(click());assertEquals(a,request("GET","/events/"+a,null).getLong("id"));
    }
    @Test public void profileUpdatePersistsOnlyTemporaryAccount() throws Exception {
        launch(EditProfileActivity.class,-1);
        waitFor(withId(R.id.editName),withText(prefix));
        onView(withId(R.id.editBio)).perform(scrollTo(),replaceText("Regression profile bio"),closeSoftKeyboard());
        onView(withId(R.id.btnSave)).perform(scrollTo(),click());
        long until=SystemClock.uptimeMillis()+15000;
        while(!request("GET","/users/"+user,null).optString("bio").equals("Regression profile bio")){assertTrue(SystemClock.uptimeMillis()<until);SystemClock.sleep(250);}
        launch(EditProfileActivity.class,-1);waitFor(withId(R.id.editBio),withText("Regression profile bio"));
        onView(withId(R.id.btnDeleteAccount)).perform(scrollTo(),click());onView(withText("Cancel")).perform(click());
        assertEquals(user,request("GET","/users/"+user,null).getInt("id"));
    }
    @Test public void ownerChangesOnlyTemporaryMemberRoleAndRemovesMember() throws Exception {
        long org=request("POST","/orgs",new JSONObject().put("name",prefix+" Roles").put("description","Role regression fixture")).getLong("id");orgs.add(org);
        long member=request("POST","/users",new JSONObject().put("name",prefix+" Member").put("password",UUID.randomUUID().toString())).getLong("id");extraUsers.add(member);
        request("POST","/orgs/"+org+"/members",new JSONObject().put("userId",user));request("POST","/orgs/"+org+"/members",new JSONObject().put("userId",member));
        launch(OrganizationMembershipActivity.class,-1);seen("Showing ");onView(withContentDescription("Search organizations")).perform(scrollTo(),replaceText(prefix),closeSoftKeyboard());
        onView(withContentDescription("View "+prefix+" Roles and its members")).perform(scrollTo(),click());seen("Your role: OWNER");
        onView(withContentDescription("Change role for "+prefix+" Member")).perform(scrollTo(),click());onView(withText("ADMIN")).perform(click());
        waitFor(withText("ADMIN"),withText("ADMIN"));
        onView(withContentDescription("Change role for "+prefix+" Member")).perform(scrollTo(),click());onView(withText("MEMBER")).perform(click());waitFor(withText("MEMBER"),withText("MEMBER"));
        onView(withContentDescription("Remove "+prefix+" Member from organization")).perform(scrollTo(),click());onView(withText("Confirm")).perform(click());seen("Showing 1 of 1 members");
        assertEquals(1,request("GET","/orgs/"+org+"/members",null).getJSONArray("rows").length());
    }
    @Test public void groupMembershipPostsAndChatRoundTripUsesPrivateFixture() throws Exception {
        long group=request("POST","/groups",new JSONObject().put("name",prefix+" Group").put("description","Temporary group").put("category","Testing")).getLong("id");groups.add(group);
        launch(MyGroupsActivity.class,-1);
        Matcher<View> card=allOf(isAssignableFrom(LinearLayout.class),hasChildCount(4),hasDescendant(withText(prefix+" Group")));
        // Select a button within this named card rather than changing an existing group.
        Matcher<View> named=groupCard(prefix+" Group");
        waitFor(withText(prefix+" Group"),withText(prefix+" Group"));
        onView(allOf(withText("Join"),isDescendantOfA(named))).perform(scrollTo(),click());
        long until=SystemClock.uptimeMillis()+15000;
        while(request("GET","/groups/user/"+user,null).getJSONArray("rows").length()!=1){assertTrue(SystemClock.uptimeMillis()<until);SystemClock.sleep(250);}
        Matcher<View> joined=groupCard(prefix+" Group");
        waitFor(allOf(withText("Posts"),isDescendantOfA(joined)),isEnabled());
        onView(allOf(withText("Posts"),isDescendantOfA(joined))).perform(scrollTo(),click());seen("No posts yet.");
        onView(withId(R.id.post_title_input)).perform(replaceText("Regression post"),closeSoftKeyboard());
        onView(withId(R.id.post_content_input)).perform(replaceText("Private fixture content"),closeSoftKeyboard());onView(withId(R.id.post_submit_button)).perform(click());seen("Private fixture content");
        onView(withId(R.id.posts_back)).perform(click());
        onView(allOf(withText("Open chat"),isDescendantOfA(joined))).perform(scrollTo(),click());seen("Connected to group "+group);
        onView(withId(R.id.chat_input)).perform(replaceText("Regression chat message"),closeSoftKeyboard());onView(withId(R.id.chat_send_button)).perform(click());seen("Regression chat message");
        onView(withId(R.id.chat_back_button)).perform(click());
        onView(allOf(withText("Leave"),isDescendantOfA(joined))).perform(scrollTo(),click());seen("You have not joined any groups yet.");
        assertEquals(0,request("GET","/groups/user/"+user,null).getJSONArray("rows").length());
        onView(withId(R.id.create_group_button)).perform(scrollTo(),click());
        onView(withHint("Group Name")).perform(replaceText(prefix+" Created group"),closeSoftKeyboard());
        onView(withHint("Description")).perform(replaceText("Temporary creation regression"),closeSoftKeyboard());
        onView(withHint("Category (example: Academic)")).perform(replaceText("Testing"),closeSoftKeyboard());onView(withText("Create")).perform(click());
        seen(prefix+" Created group");JSONArray created=request("GET","/groups/user/"+user,null).getJSONArray("rows");assertEquals(1,created.length());groups.add(created.getJSONObject(0).getLong("id"));
    }
    @Test public void loginValidationHomeTabsAndLogoutUseOwnedAccount() throws Exception {
        launch(LoginActivity.class,-1);onView(withId(R.id.btnLogin)).perform(click());seen("Please enter both name and password.");
        onView(withId(R.id.editUsername)).perform(replaceText(prefix),closeSoftKeyboard());onView(withId(R.id.editPassword)).perform(replaceText("wrong"),closeSoftKeyboard());onView(withId(R.id.btnLogin)).perform(click());seen("Incorrect name or password.");
        onView(withId(R.id.editPassword)).perform(replaceText(secret),closeSoftKeyboard());onView(withId(R.id.btnLogin)).perform(click());waitFor(withId(R.id.home_nav),isDisplayed());
        onView(withText("Groups")).perform(click());onView(withId(R.id.home_my_groups_button)).check(matches(isDisplayed()));
        onView(withText("Orgs")).perform(click());onView(withId(R.id.organizations_button)).check(matches(isDisplayed()));
        onView(withText("Profile")).perform(click());onView(withId(R.id.logout_button)).perform(click());waitFor(withId(R.id.btnLogin),isDisplayed());
    }
    @Test public void signupRejectsInvalidInputThenCreatesSeparateAccount() throws Exception {
        launch(SignupActivity.class,-1);onView(withId(R.id.signupSubmit)).perform(click());seen("Enter a name, valid email, and password.");
        onView(withId(R.id.signupName)).perform(replaceText(prefix+" Signup"),closeSoftKeyboard());
        onView(withId(R.id.signupEmail)).perform(replaceText("coverage@example.invalid"),closeSoftKeyboard());
        onView(withId(R.id.signupPassword)).perform(replaceText(secret),closeSoftKeyboard());onView(withId(R.id.signupConfirmation)).perform(replaceText("mismatch"),closeSoftKeyboard());onView(withId(R.id.signupSubmit)).perform(click());seen("Passwords do not match.");
        onView(withId(R.id.signupConfirmation)).perform(replaceText(secret),closeSoftKeyboard());onView(withId(R.id.signupSubmit)).perform(click());waitFor(withId(R.id.btnLogin),isDisplayed());
        JSONArray rows=request("GET","/users",null).getJSONArray("rows");boolean found=false;
        for(int i=0;i<rows.length();i++){JSONObject u=rows.getJSONObject(i);if(u.optString("name").equals(prefix+" Signup")){extraUsers.add(u.getLong("id"));found=true;}}
        assertTrue("Created account must persist",found);onView(withId(R.id.editUsername)).check(matches(withText(prefix+" Signup")));
    }
    @Test public void memberCanJoinAndLeaveOnlyTemporaryOrganization() throws Exception {
        long org=request("POST","/orgs",new JSONObject().put("name",prefix+" Leave").put("description","Membership regression fixture")).getLong("id");orgs.add(org);
        long owner=request("POST","/users",new JSONObject().put("name",prefix+" Owner").put("password",UUID.randomUUID().toString())).getLong("id");extraUsers.add(owner);
        request("POST","/orgs/"+org+"/members",new JSONObject().put("userId",owner));
        launch(OrganizationMembershipActivity.class,-1);seen("Showing ");onView(withContentDescription("Search organizations")).perform(scrollTo(),replaceText(prefix),closeSoftKeyboard());
        onView(withContentDescription("View "+prefix+" Leave and its members")).perform(scrollTo(),click());seen("Not a member");tap("Join organization");seen("Your role: MEMBER");tap("Leave organization");onView(withText("Confirm")).perform(click());seen("Your role: Not a member");
        assertEquals(1,request("GET","/orgs/"+org+"/members",null).getJSONArray("rows").length());
    }
    void chooseDateTime(int hour) {
        onView(isAssignableFrom(DatePicker.class)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(new androidx.test.espresso.ViewAction(){
            public Matcher<View> getConstraints(){return isAssignableFrom(DatePicker.class);}
            public String getDescription(){return "Choose December 20, 2026";}
            public void perform(androidx.test.espresso.UiController ui,View view){((DatePicker)view).updateDate(2026,11,20);ui.loopMainThreadUntilIdle();}
        });
        onView(withText("OK")).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(click());
        onView(isAssignableFrom(TimePicker.class)).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(new androidx.test.espresso.ViewAction(){
            public Matcher<View> getConstraints(){return isAssignableFrom(TimePicker.class);}
            public String getDescription(){return "Choose event time";}
            public void perform(androidx.test.espresso.UiController ui,View view){TimePicker t=(TimePicker)view;t.setHour(hour);t.setMinute(0);ui.loopMainThreadUntilIdle();}
        });
        onView(withText("OK")).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(click());
    }
    @Test public void newEventRequiresCompleteRangeAndPersistsPickedTimes() throws Exception {
        if(screen!=null)screen.close();screen=ActivityScenario.launch(new Intent(context,EventEditorActivity.class).putExtra("userId",user));
        waitFor(withText("Create event"),isEnabled());tap("Create event");seen("Enter a valid whole-number capacity.");
        onView(withHint("Event name")).perform(scrollTo(),replaceText(prefix+" Created"),closeSoftKeyboard());
        onView(withHint("Category")).perform(replaceText("Test"),closeSoftKeyboard());onView(withHint("Location")).perform(replaceText("Test location"),closeSoftKeyboard());
        onView(withHint("Capacity (0 for open attendance)")).perform(replaceText("0"),closeSoftKeyboard());tap("Create event");seen("Choose a valid event date and start time.");
        tap("Choose event date and start time");chooseDateTime(10);tap("Create event");seen("Choose an end date/time after the event start");
        tap("Choose event end date and time");chooseDateTime(11);
        screen.recreate();seen(prefix+" Created");tap("Create event");
        long until=SystemClock.uptimeMillis()+15000;JSONObject created=null;
        while(created==null){JSONArray rows=request("GET","/events",null).getJSONArray("rows");for(int i=0;i<rows.length();i++)if(rows.getJSONObject(i).optString("name").equals(prefix+" Created"))created=rows.getJSONObject(i);if(created==null){assertTrue(SystemClock.uptimeMillis()<until);SystemClock.sleep(250);}}
        events.add(created.getLong("id"));assertTrue(created.getString("startTime").startsWith("2026-12-20T10:00"));assertTrue(created.getString("endTime").startsWith("2026-12-20T11:00"));
        launch(EventEditorActivity.class,created.getLong("id"));seen(prefix+" Created");tap("Delete event");onView(withText("Delete")).perform(click());
    }
    Matcher<View> groupCard(String name){
        return new org.hamcrest.TypeSafeMatcher<View>(){
            public void describeTo(org.hamcrest.Description d){d.appendText("group card with direct title "+name);}
            public boolean matchesSafely(View v){
                if(!(v instanceof LinearLayout))return false;
                LinearLayout parent=(LinearLayout)v;
                for(int i=0;i<parent.getChildCount();i++){
                    View child=parent.getChildAt(i);
                    if(child instanceof TextView && ((TextView)child).getText().toString().equals(name))return true;
                }
                return false;
            }
        };
    }
    @Test public void deletedEventShowsLoadFailureInsteadOfEditableDraft() throws Exception {
        long id=event(" Removed","2026-12-20T10:00:00","2026-12-20T11:00:00");request("DELETE","/events/"+id,null);
        launch(EventEditorActivity.class,id);seen("Could not load event.");
        onView(withHint("Event name")).check(matches(not(isEnabled())));
        launch(EventRsvpActivity.class,id);seen("Attendance unavailable (HTTP 404)");
        onView(withText("RSVP: I'm going")).check(matches(not(isEnabled())));tap("Refresh attendance");seen("Attendance unavailable (HTTP 404)");
    }
    @Test public void unavailableScheduleAndMembershipNeverClaimVerifiedEmptyData() throws Exception {
        if(screen!=null)screen.close();
        screen=ActivityScenario.launch(new Intent(context,MyScheduleActivity.class).putExtra("userId",Integer.MAX_VALUE));
        seen("Your schedule could not be loaded.");tap("Show all registrations");seen("Schedule unavailable.");tap("Refresh my schedule");seen("Your schedule could not be loaded.");
        if(screen!=null)screen.close();screen=ActivityScenario.launch(new Intent(context,OrganizationMembershipActivity.class).putExtra("userId",Integer.MAX_VALUE));
        seen("Your memberships are unavailable");onView(withText("My organizations only")).check(matches(not(isEnabled())));
    }
    // Responses are wrapped only when the server returns a JSON array.
    JSONObject request(String method,String path,JSONObject body)throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(BackendConfig.BASE_URL+path).openConnection();c.setRequestMethod(method);c.setConnectTimeout(10000);c.setReadTimeout(10000);
        try{
            if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes("UTF-8"));}}
            int code=c.getResponseCode();assertTrue(method+" "+path+" HTTP "+code,code>=200&&code<300);
            String text="";try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);text=out.toString("UTF-8");}
            return text.isEmpty()?new JSONObject():text.startsWith("[")?new JSONObject().put("rows",new JSONArray(text)):new JSONObject(text);
        }finally{c.disconnect();}
    }
    void requestIfPresent(String method,String path)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(BackendConfig.BASE_URL+path).openConnection();c.setRequestMethod(method);c.setConnectTimeout(10000);c.setReadTimeout(10000);
        try{int code=c.getResponseCode();assertTrue("Cleanup "+path+" HTTP "+code,(code>=200&&code<300)||code==404);}finally{c.disconnect();}
    }
}

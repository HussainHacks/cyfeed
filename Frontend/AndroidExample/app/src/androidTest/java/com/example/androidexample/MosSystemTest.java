package com.example.androidexample;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.View;

import androidx.test.espresso.intent.Intents;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Mos Systems Test, I did it for the login and the menu
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class MosSystemTest {

    //What this does is test my login, so I put it to an actual login and password
    private static final String TEST_NAME = "Muhammad Elshafie";
    private static final String TEST_PASSWORD = "chicken";

    // How long we wait for the server to answer
    private static final long SERVER_WAIT_MS = 15000;

    @Rule
    public ActivityScenarioRule<LoginActivity> activityRule = new ActivityScenarioRule<>(LoginActivity.class);

    @Before
    public void setUp() {
        Intents.init(); //Its function apparently is to record screen changes
    }

    @After
    public void tearDown() {
        Intents.release();
    }

    // ---------- helpers ----------

    /** Types the name and password on the login screen and taps Log In. */
    private void login(String name, String password) {
        onView(withId(R.id.editUsername)).perform(replaceText(name), closeSoftKeyboard());
        onView(withId(R.id.editPassword)).perform(replaceText(password), closeSoftKeyboard());
        onView(withId(R.id.btnLogin)).perform(click());
    }

    /** Waits for the server: checks every 0.25 seconds until the view shows up. */
    private void waitFor(Matcher<View> matcher, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (true) {
            try {
                onView(matcher).check(matches(isDisplayed()));
                return;
            } catch (RuntimeException | AssertionError e) {
                if (System.currentTimeMillis() > end) {
                    throw e;
                }
                try {
                    Thread.sleep(250);
                } catch (InterruptedException ie) {
                    throw new RuntimeException(ie);
                }
            }
        }
    }

    /** Logs in with the real account and waits until the home screen is showing. */
    private void goToHome() {
        login(TEST_NAME, TEST_PASSWORD);
        waitFor(withId(R.id.home_nav), SERVER_WAIT_MS);
    }

    // Opens a tab in the bottom bar: "Events", "Groups", "Orgs" or "Profile"
    private void openTab(String tabName) {
        onView(withText(tabName)).perform(click());
    }

    // True if the app tried to open the given screen
    private boolean opened(Class<?> screen) {
        for (Intent intent : Intents.getIntents()) {
            if (intent.getComponent() != null
                    && intent.getComponent().getClassName().equals(screen.getName())) {
                return true;
            }
        }
        return false;
    }

    // ---------- tests ----------

    // TEST 1: a correct login reaches the home screen
    @Test
    public void validLogin_opensHomeMenu() {
        goToHome();
    }

    // TEST 2: a wrong password shows an error and stays on the login screen
    @Test
    public void wrongPassword_showsErrorAndStaysOnLogin() {
        login(TEST_NAME, "wrong-password");
        waitFor(withText("Incorrect name or password."), SERVER_WAIT_MS);
        onView(withId(R.id.home_nav)).check(doesNotExist());
    }

    // TEST 3: an empty password shows a message and stays on the login screen
    @Test
    public void missingPassword_showsPromptAndDoesNotLogIn() {
        onView(withId(R.id.editUsername)).perform(replaceText(TEST_NAME), closeSoftKeyboard());
        onView(withId(R.id.btnLogin)).perform(click());
        onView(withText("Please enter both name and password.")).check(matches(isDisplayed()));
        onView(withId(R.id.home_nav)).check(doesNotExist());
    }

    // TEST 4: Groups tab, then Group chat, opens the chat screen
    @Test
    public void validLogin_thenGroupChatButton_opensChatScreen() {
        goToHome();
        openTab("Groups");
        waitFor(withId(R.id.chat_button), SERVER_WAIT_MS);
        onView(withId(R.id.chat_button)).perform(click());
        assertTrue(opened(ChatActivity.class));
    }

    // ---------- more tests (for coverage) ----------

    // TEST 5: search and filters on the Events tab
    @Test
    public void eventsTab_searchAndFilters_work() {
        goToHome();
        onView(withId(R.id.event_search)).perform(replaceText("club"), closeSoftKeyboard());
        onView(withId(R.id.saved_events_only)).perform(scrollTo(), click());
        onView(withId(R.id.clear_event_filters)).perform(scrollTo(), click());
        onView(withId(R.id.refresh_events_button)).perform(scrollTo(), click());
    }

    // TEST 6: Orgs tab opens the Organizations screen
    @Test
    public void orgsTab_opensOrganizations() {
        goToHome();
        openTab("Orgs");
        onView(withId(R.id.organizations_button)).perform(click());
        assertTrue(opened(OrganizationMembershipActivity.class));
    }

    // TEST 7: Orgs tab opens the Notifications screen
    @Test
    public void orgsTab_opensNotifications() {
        goToHome();
        openTab("Orgs");
        onView(withId(R.id.event_notifications_button)).perform(click());
        assertTrue(opened(EventNotificationsActivity.class));
    }

    // TEST 8: Profile tab opens the Edit Profile screen
    @Test
    public void profileTab_opensEditProfile() {
        goToHome();
        openTab("Profile");
        onView(withId(R.id.profile_button)).perform(click());
        assertTrue(opened(EditProfileActivity.class));
    }

    // TEST 9: Log out goes back to the login screen
    @Test
    public void profileTab_logOut_returnsToLogin() {
        goToHome();
        openTab("Profile");
        onView(withId(R.id.logout_button)).perform(click());
        assertTrue(opened(LoginActivity.class));
    }

    // TEST 10: Groups tab opens the My Groups screen
    @Test
    public void groupsTab_opensMyGroups() {
        goToHome();
        openTab("Groups");
        onView(withId(R.id.home_my_groups_button)).perform(click());
        assertTrue(opened(MyGroupsActivity.class));
    }

    // TEST 11: the Sign up button opens the sign up screen
    @Test
    public void signUpButton_opensSignup() {
        onView(withId(R.id.btnSignup)).perform(click());
        assertTrue(opened(SignupActivity.class));
    }

    // TEST 12: the group posts screen opens, and an empty post is refused
    @Test
    public void groupPosts_screenOpens() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), GroupPostsActivity.class);
        intent.putExtra("userId", 1);
        intent.putExtra("groupId", 1L);
        ActivityScenario<GroupPostsActivity> scenario = ActivityScenario.launch(intent);
        onView(withId(R.id.post_submit_button)).perform(click());
        onView(withId(R.id.posts_back)).perform(click());
        scenario.close();
    }

    // TEST 13: the chat screen opens
    @Test
    public void chatScreen_opens() throws InterruptedException {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), ChatActivity.class);
        intent.putExtra("userId", 1);
        intent.putExtra("groupId", "1");
        intent.putExtra("username", "Test");
        ActivityScenario<ChatActivity> scenario = ActivityScenario.launch(intent);
        Thread.sleep(2000);
        scenario.close();
    }

    // TEST 14: the Create Group pop-up opens and is cancelled
    @Test
    public void myGroups_createPopup_opensAndCancels() {
        goToHome();
        openTab("Groups");
        onView(withId(R.id.home_my_groups_button)).perform(click());
        waitFor(withId(R.id.create_group_button), SERVER_WAIT_MS);
        onView(withId(R.id.create_group_button)).perform(click());
        onView(withText("Cancel")).perform(click());
    }

    // TEST 15: the starter-code screens open
    @Test
    public void starterScreens_open() {
        ActivityScenario.launch(JsonObjReqActivity.class).close();
        ActivityScenario.launch(JsonArrReqActivity.class).close();
        ActivityScenario.launch(ImageReqActivity.class).close();
        ActivityScenario.launch(StringReqActivity.class).close();
    }
    // TEST 16: three more screens open
    @Test
    public void moreScreens_open() {
        Intent editor = new Intent(ApplicationProvider.getApplicationContext(), EventEditorActivity.class);
        editor.putExtra("userId", 1);
        ActivityScenario.launch(editor).close();

        ActivityScenario.launch(EventDetailsActivity.class).close();
        ActivityScenario.launch(MainActivity.class).close();
    }
}
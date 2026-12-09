package com.example.androidexample;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.UUID;
import static org.junit.Assert.*;

/** Storage-only tests using disposable preferences; no server writes or UI actions. */
@RunWith(AndroidJUnit4.class)
public class SavedEventsStoreTest {
    private Context context;
    private String file;
    private SharedPreferences preferences;

    @Before public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        file = "saved_events_test_" + UUID.randomUUID();
        preferences = context.getSharedPreferences(file, Context.MODE_PRIVATE);
    }

    @After public void tearDown() { context.deleteSharedPreferences(file); }

    @Test public void savesAcrossStoreInstancesAndUnsavePersists() {
        SavedEventsStore first = new SavedEventsStore(preferences, "server-a", 1);
        first.setSaved(7, true);
        first.setSaved(9, true);
        SavedEventsStore reopened = new SavedEventsStore(preferences, "server-a", 1);
        assertTrue(reopened.isSaved(7));
        assertTrue(reopened.isSaved(9));
        reopened.setSaved(7, false);
        assertFalse(first.isSaved(7));
        assertTrue(first.isSaved(9));
    }

    @Test public void isolatesAccountsAndServersAndClearsOnlyDeletedAccount() {
        SavedEventsStore one = new SavedEventsStore(preferences, "server-a", 1);
        SavedEventsStore two = new SavedEventsStore(preferences, "server-a", 2);
        SavedEventsStore otherServer = new SavedEventsStore(preferences, "server-b", 1);
        one.setSaved(7, true);
        assertFalse(two.isSaved(7));
        assertFalse(otherServer.isSaved(7));
        two.setSaved(8, true);
        one.clearAccount();
        assertFalse(one.isSaved(7));
        assertTrue(two.isSaved(8));
    }

    @Test public void rejectsInvalidIdsAndRepeatedSavesAreIdempotent() {
        SavedEventsStore invalid = new SavedEventsStore(preferences, "server-a", -1);
        invalid.setSaved(7, true);
        assertFalse(invalid.isSaved(7));
        SavedEventsStore valid = new SavedEventsStore(preferences, "server-a", 1);
        valid.setSaved(-1, true);
        valid.setSaved(0, true);
        assertFalse(valid.isSaved(-1));
        assertFalse(valid.isSaved(0));
        valid.setSaved(7, true);
        valid.setSaved(7, true);
        valid.setSaved(7, false);
        assertFalse(valid.isSaved(7));
    }
}

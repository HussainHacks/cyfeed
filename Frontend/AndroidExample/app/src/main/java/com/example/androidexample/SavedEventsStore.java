package com.example.androidexample;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Device-local bookmarks, isolated by server and signed-in user ID. */
final class SavedEventsStore {
    private final SharedPreferences preferences;
    private final String accountKey;

    SavedEventsStore(Context context, long userId) {
        this(context.getApplicationContext().getSharedPreferences("saved_events", Context.MODE_PRIVATE),
                BackendConfig.BASE_URL, userId);
    }

    SavedEventsStore(SharedPreferences preferences, String server, long userId) {
        this.preferences = preferences;
        accountKey = userId > 0 ? server + "|user:" + userId : null;
    }

    boolean isSaved(long eventId) {
        return eventId > 0 && ids().contains(Long.toString(eventId));
    }

    void setSaved(long eventId, boolean saved) {
        if (accountKey == null || eventId <= 0) return;
        Set<String> updated = ids();
        if (saved) updated.add(Long.toString(eventId));
        else updated.remove(Long.toString(eventId));
        preferences.edit().putStringSet(accountKey, updated).apply();
    }

    void clearAccount() {
        if (accountKey != null) preferences.edit().remove(accountKey).apply();
    }

    private Set<String> ids() {
        // SharedPreferences owns its returned set: never mutate it directly.
        return accountKey == null ? new HashSet<>() : new HashSet<>(
                preferences.getStringSet(accountKey, Collections.emptySet()));
    }
}

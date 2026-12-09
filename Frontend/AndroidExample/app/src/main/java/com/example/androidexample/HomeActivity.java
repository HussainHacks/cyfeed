package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Homepage that loads campus events from the team's Spring Boot backend. */
public class HomeActivity extends AppCompatActivity {
    public static final String EXTRA_EVENT_ID = "EVENT_ID";

    public static final String EXTRA_EVENT_NAME = "EVENT_NAME";
    public static final String EXTRA_EVENT_CATEGORY = "EVENT_CATEGORY";
    public static final String EXTRA_EVENT_LOCATION = "EVENT_LOCATION";
    public static final String EXTRA_EVENT_CAPACITY = "EVENT_CAPACITY";

    private LinearLayout eventsContainer;
    private TextView statusText;
    private EditText searchInput;
    private Spinner categoryFilter;
    private CheckBox savedOnly;
    private CheckBox hideCancelled;
    private Spinner eventOrder;
    private SavedEventsStore savedEvents;
    private final List<JSONObject> events = new ArrayList<>();
    private final List<String> categoryKeys = new ArrayList<>();
    private String selectedCategory = "";
    private boolean loading;
    private boolean loadFailed;
    private JsonArrayRequest eventsRequest;

    // ADDED: which user logged in. LoginActivity hands us this id.
    private int userId;

    // Tabs: the four sections and the bottom bar that switches between them.
    private View[] tabSections;
    private ViewGroup homeNav;
    private int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        AppInsets.apply(this);

        // Read the signed-in user's ID passed by LoginActivity.
        userId = getIntent().getIntExtra("userId", -1);
        if (userId <= 0) {
            Intent login = new Intent(this, LoginActivity.class);
            login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(login);
            finish();
            return;
        }
        savedEvents = new SavedEventsStore(this, userId);

        eventsContainer = findViewById(R.id.events_container);
        statusText = findViewById(R.id.events_status_text);
        searchInput = findViewById(R.id.event_search);
        categoryFilter = findViewById(R.id.event_category_filter);
        savedOnly = findViewById(R.id.saved_events_only);
        hideCancelled = findViewById(R.id.hide_cancelled_events);
        eventOrder = findViewById(R.id.event_order);
        eventOrder.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Server order", "Start time: earliest first", "Name: A–Z"}));
        if (savedInstanceState != null) {
            selectedCategory = savedInstanceState.getString("eventCategory", "");
            searchInput.setText(savedInstanceState.getString("eventQuery", ""));
            savedOnly.setChecked(savedInstanceState.getBoolean("savedOnly", false));
            hideCancelled.setChecked(savedInstanceState.getBoolean("hideCancelled", false));
            eventOrder.setSelection(savedInstanceState.getInt("eventOrder", 0));
        }
        savedOnly.setOnCheckedChangeListener((button, checked) -> renderEvents());
        hideCancelled.setOnCheckedChangeListener((button, checked) -> renderEvents());
        eventOrder.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { renderEvents(); }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        updateCategories();
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderEvents(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        categoryFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCategory = categoryKeys.get(position);
                renderEvents();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        findViewById(R.id.clear_event_filters).setOnClickListener(v -> {
            selectedCategory = "";
            savedOnly.setChecked(false);
            hideCancelled.setChecked(false); eventOrder.setSelection(0);
            categoryFilter.setSelection(0);
            searchInput.setText("");
            renderEvents();
        });
        View refreshButton = findViewById(R.id.refresh_events_button);
        View profileButton = findViewById(R.id.profile_button); // ADDED

        refreshButton.setOnClickListener(view -> loadEvents());
        findViewById(R.id.organizations_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, OrganizationMembershipActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });
        findViewById(R.id.event_notifications_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, EventNotificationsActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });
        android.view.View create = findViewById(R.id.create_event_button);
        create.setEnabled(false);
        com.android.volley.toolbox.JsonObjectRequest roleRequest = new com.android.volley.toolbox.JsonObjectRequest(
                Request.Method.GET, Const.URL_USERS + "/" + userId, null,
                user -> create.setEnabled(EventPermissions.manages(user.optString("role"))),
                error -> create.setEnabled(false));
        roleRequest.setShouldCache(false);
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(roleRequest);
        create.setOnClickListener(v -> {
            Intent intent = new Intent(this, EventEditorActivity.class);
            intent.putExtra("userId", userId); startActivity(intent);
        });

        // ADDED: open the Edit Profile screen for the logged-in user.
        profileButton.setOnClickListener(view -> {
            Intent intent = new Intent(HomeActivity.this, EditProfileActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });

        // ADDED: log out and return to the login screen.
        View logoutButton = findViewById(R.id.logout_button);
        logoutButton.setOnClickListener(view -> {
            Intent intent = new Intent(HomeActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });


        // Added open the group chat screen for the user
        View chatButton = findViewById(R.id.chat_button);
        chatButton.setOnClickListener(v -> {
            Intent i = new Intent(HomeActivity.this, ChatActivity.class);
            i.putExtra("userId", userId);
            startActivity(i);
        });

        // Open My Groups (list, join, leave, create) from the Groups tab.
        findViewById(R.id.home_my_groups_button).setOnClickListener(v -> {
            Intent intent = new Intent(this, MyGroupsActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });

        findViewById(R.id.my_schedule_button).setOnClickListener(v -> {
            startActivity(new Intent(this,MyScheduleActivity.class).putExtra("userId",userId));
        });

        // Bottom tab bar: tapping a tab shows one section and hides the others.
        homeNav = findViewById(R.id.home_nav);
        tabSections = new View[]{
                findViewById(R.id.tab_events), findViewById(R.id.tab_groups),
                findViewById(R.id.tab_orgs), findViewById(R.id.tab_profile)};
        for (int i = 0; i < homeNav.getChildCount(); i++) {
            final int position = i;
            homeNav.getChildAt(i).setOnClickListener(v -> showTab(position));
        }
        showTab(savedInstanceState == null ? 0 : savedInstanceState.getInt("homeTab", 0));

    }
    /** Shows one tab's section and highlights its icon in the bottom bar. */
    private void showTab(int position) {
        currentTab = position;
        for (int i = 0; i < tabSections.length; i++) {
            tabSections[i].setVisibility(i == position ? View.VISIBLE : View.GONE);
        }
        for (int i = 0; i < homeNav.getChildCount(); i++) {
            boolean selected = i == position;
            ViewGroup item = (ViewGroup) homeNav.getChildAt(i);
            ImageView icon = (ImageView) item.getChildAt(0);
            TextView label = (TextView) item.getChildAt(1);
            int color = ContextCompat.getColor(this, selected ? R.color.isu_cardinal : R.color.cyfeedMuted);
            icon.setColorFilter(color);
            label.setTextColor(color);
            if (selected) {
                item.setBackgroundResource(R.drawable.home_bg_icon);
                item.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFF9E3E7));
            } else {
                item.setBackground(null);
                item.setBackgroundTintList(null);
            }
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (userId > 0) loadEvents();
    }

    @Override protected void onStop() {
        if (eventsRequest != null) eventsRequest.cancel();
        super.onStop();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        if (searchInput != null) {
            state.putString("eventQuery", searchInput.getText().toString());
            state.putString("eventCategory", selectedCategory);
            state.putBoolean("savedOnly", savedOnly.isChecked());
            state.putBoolean("hideCancelled", hideCancelled.isChecked());
            state.putInt("eventOrder", eventOrder.getSelectedItemPosition());
        }
        state.putInt("homeTab", currentTab);
        super.onSaveInstanceState(state);
    }

    private void loadEvents() {
        if (eventsRequest != null) eventsRequest.cancel();
        loading = true;
        loadFailed = false;
        renderEvents();

        eventsRequest = new JsonArrayRequest(
                Request.Method.GET,
                BackendConfig.BASE_URL + "/events",
                null,
                response -> {
                    loading = false;
                    events.clear();
                    for (int index = 0; index < response.length(); index++) {
                        JSONObject event = response.optJSONObject(index);
                        if (event != null) {
                            events.add(event);
                        }
                    }
                    updateCategories();
                    renderEvents();
                },
                error -> {
                    loading = false;
                    loadFailed = true;
                    renderEvents();
                }
        );

        // Re-check the server on refresh and after editing/deleting an event.
        eventsRequest.setShouldCache(false);
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(eventsRequest);
    }

    private void updateCategories() {
        Map<String, String> categories = new TreeMap<>();
        for (JSONObject event : events) {
            String category = event.optString("category", "").trim();
            if (!category.isEmpty()) categories.put(EventSearch.normalize(category), category);
        }
        // Retain a selected category if its final event was removed or renamed.
        if (!selectedCategory.isEmpty()) categories.putIfAbsent(selectedCategory, selectedCategory);
        categoryKeys.clear();
        categoryKeys.add("");
        List<String> labels = new ArrayList<>();
        labels.add("All categories");
        for (Map.Entry<String, String> category : categories.entrySet()) {
            categoryKeys.add(category.getKey());
            labels.add(category.getValue());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilter.setAdapter(adapter);
        categoryFilter.setSelection(categoryKeys.indexOf(selectedCategory));
    }

    private void renderEvents() {
        eventsContainer.removeAllViews();
        int matches = 0;
        int availableSaved = 0;
        String query = searchInput.getText().toString();
        List<JSONObject> ordered = new ArrayList<>(events);
        if (eventOrder.getSelectedItemPosition() == 1)
            ordered.sort((a,b) -> EventSchedule.compareStart(a.optString("startTime"), b.optString("startTime")));
        else if (eventOrder.getSelectedItemPosition() == 2)
            ordered.sort((a,b) -> a.optString("name").compareToIgnoreCase(b.optString("name")));
        for (JSONObject event : ordered) {
            boolean saved = savedEvents.isSaved(event.optLong("id", -1));
            if (saved) availableSaved++;
            if ((!savedOnly.isChecked() || saved)
                    && (!hideCancelled.isChecked() || !event.optBoolean("cancelled"))
                    && EventSearch.matches(event.optString("name", ""), event.optString("location", ""),
                    event.optString("category", ""), query, selectedCategory)) {
                addEventCard(event);
                matches++;
            }
        }
        int total = savedOnly.isChecked() ? availableSaved : events.size();
        String result = savedOnly.isChecked() && availableSaved == 0
                ? "No saved events available. Turn off Saved only to find events to save."
                : events.isEmpty() ? "No events have been posted yet."
                : matches == 0 ? "No events match. Try another search or clear filters."
                : "Showing " + matches + " of " + total
                + (savedOnly.isChecked() ? " saved events" : " events");
        if (loading) result = "Loading campus events…";
        if (loadFailed) result = events.isEmpty()
                ? "Unable to load events. Tap Refresh events to retry."
                : "Refresh failed. Showing previously loaded events.\n" + result;
        statusText.setText(result);
    }

    private void addEventCard(JSONObject event) {
        String name = event.optString("name", "Untitled event");
        String category = event.optString("category", "Campus event");
        String location = event.optString("location", "Location to be announced");
        int capacity = event.optInt("capacity", 0);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackgroundResource(R.drawable.bg_event_card);
        card.setElevation(dp(3));
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(cardParams);
        TextView schedule = new TextView(this);
        schedule.setText((event.optBoolean("cancelled") ? "CANCELED · " : "") + EventSchedule.display(event.optString("startTime")));
        schedule.setTextColor(ContextCompat.getColor(this, R.color.isu_cardinal_dark));
        card.addView(schedule);

        TextView categoryLabel = new TextView(this);
        categoryLabel.setText(category.toUpperCase());
        categoryLabel.setTextColor(ContextCompat.getColor(this, R.color.isu_cardinal));
        categoryLabel.setTextSize(12);
        categoryLabel.setTypeface(categoryLabel.getTypeface(), android.graphics.Typeface.BOLD);
        card.addView(categoryLabel);

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextColor(ContextCompat.getColor(this, R.color.black));
        title.setTextSize(21);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setPadding(0, dp(7), 0, 0);
        card.addView(title);

        TextView locationText = new TextView(this);
        locationText.setText("Location: " + location);
        locationText.setTextColor(ContextCompat.getColor(this, R.color.cyfeed_text));
        locationText.setTextSize(15);
        locationText.setPadding(0, dp(9), 0, 0);
        card.addView(locationText);

        TextView capacityText = new TextView(this);
        capacityText.setText(capacity > 0 ? "Capacity: " + capacity : "Open attendance");
        capacityText.setTextColor(ContextCompat.getColor(this, R.color.cyfeed_text));
        capacityText.setTextSize(14);
        capacityText.setPadding(0, dp(5), 0, 0);
        card.addView(capacityText);

        long eventId = event.optLong("id", -1);
        Button saveButton = new Button(this);
        saveButton.setAllCaps(false);
        saveButton.setText(savedEvents.isSaved(eventId) ? "Saved · Unsave" : "Save event");
        saveButton.setContentDescription((savedEvents.isSaved(eventId) ? "Unsave " : "Save ") + name);
        saveButton.setTextColor(ContextCompat.getColor(this, R.color.isu_cardinal_dark));
        saveButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.isu_gold)));
        saveButton.setEnabled(eventId > 0);
        saveButton.setOnClickListener(v -> {
            boolean save = !savedEvents.isSaved(eventId);
            savedEvents.setSaved(eventId, save);
            renderEvents();
        });
        card.addView(saveButton);

        TextView action = new TextView(this);
        action.setText("View details  ›");
        action.setTextColor(ContextCompat.getColor(this, R.color.isu_cardinal));
        action.setTextSize(14);
        action.setGravity(Gravity.END);
        action.setPadding(0, dp(12), 0, 0);
        card.addView(action);

        card.setOnClickListener(view -> {
            Intent intent = new Intent(this, EventEditorActivity.class);
            intent.putExtra(EXTRA_EVENT_ID, event.optLong("id", -1));
            intent.putExtra("userId", userId);
            intent.putExtra("details", true);
            startActivity(intent);
        });
        eventsContainer.addView(card);
    }

    private void openEventDetails(
            String name, String category, String location, int capacity) {
        Intent intent = new Intent(this, EventDetailsActivity.class);
        intent.putExtra(EXTRA_EVENT_NAME, name);
        intent.putExtra(EXTRA_EVENT_CATEGORY, category);
        intent.putExtra(EXTRA_EVENT_LOCATION, location);
        intent.putExtra(EXTRA_EVENT_CAPACITY, capacity);
        startActivity(intent);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

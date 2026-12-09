package com.example.androidexample;

import android.os.Bundle;
import android.widget.*;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.Request;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.JsonArrayRequest;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Attendance summary and per-account RSVP actions against existing team APIs. */
public class EventRsvpActivity extends AppCompatActivity {
    protected long eventId;
    protected int userId;
    protected LinearLayout page;
    protected TextView status;
    private Button join, leave, refresh, attendees;
    private TextView emailHeading, emailDetails;
    private CheckBox reminderEmails;
    private boolean bindingEmailPreferences;
    private boolean supportsEmailPreferences;
    private boolean mayViewAttendees;
    private EventAttendance attendance;
    private boolean pending, ready;
    private boolean checkingSchedule;
    private final Object readTag = new Object();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        eventId = getIntent().getLongExtra(HomeActivity.EXTRA_EVENT_ID, -1);
        userId = getIntent().getIntExtra("userId", -1);
        if (eventId <= 0 || userId <= 0) { finish(); return; }
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(22 * getResources().getDisplayMetrics().density); page.setPadding(p,p,p,p);
        page.setBackgroundColor(getColor(R.color.isu_cream)); scroll.addView(page); setContentView(scroll); AppInsets.apply(this);
        addButton("Back to event", () -> { if (!pending) finish(); });
        label("Event RSVP", 26);
        status = label("Loading attendance…", 17); status.setAccessibilityLiveRegion(1);
        buildEmailPanel();
        join = addButton("RSVP: I'm going", this::checkScheduleBeforeJoining);
        leave = addButton("Cancel my RSVP", () -> new AlertDialog.Builder(this)
                .setMessage("Cancel your RSVP? This does not cancel the event.")
                .setNegativeButton("Keep RSVP", null).setPositiveButton("Cancel RSVP", (d,w) -> change(Request.Method.DELETE)).show());
        refresh = addButton("Refresh attendance", this::load);
        attendees = addButton("View attendees", this::loadAttendees);
        attendees.setVisibility(View.GONE);
        controls();
    }
    @Override protected void onStart() { super.onStart(); if (userId > 0 && eventId > 0) load(); }
    @Override protected void onStop() {
        if(checkingSchedule){checkingSchedule=false;pending=false;}
        VolleySingleton.getInstance(getApplicationContext()).getRequestQueue().cancelAll(readTag); super.onStop();
    }
    private void controls() {
        join.setEnabled(ready && !pending && attendance != null && attendance.canJoin());
        leave.setEnabled(ready && !pending && attendance != null && attendance.going);
        refresh.setEnabled(!pending);
        reminderEmails.setEnabled(ready && !pending && supportsEmailPreferences && attendance != null && attendance.going);
    }
    protected void summaryLoaded(boolean canViewAttendees) {
        mayViewAttendees = canViewAttendees;
        attendees.setVisibility(canViewAttendees ? View.VISIBLE : View.GONE);
        attendees.setEnabled(canViewAttendees && !pending);
    }
    private String base() { return Const.URL_EVENTS + "/" + eventId + "/rsvp"; }
    private void load() {
        if (pending) return;
        ready = false; controls(); status.setText("Loading attendance…");
        emailDetails.setText("Checking email status…");
        VolleySingleton.getInstance(getApplicationContext()).getRequestQueue().cancelAll(readTag);
        summaryLoaded(false);
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, base() + "/RSVPList?userId=" + userId, null,
                data -> {
                    if (isDestroyed()) return;
                    try {
                        attendance = new EventAttendance(data.getLong("count"), data.getInt("capacity"),
                                data.getBoolean("going"), data.getBoolean("cancelled"));
                        ready = true; status.setText(attendance.summary());
                        summaryLoaded(data.optBoolean("canViewAttendees"));
                        renderEmailPanel(data);
                    } catch (Exception e) { status.setText("Invalid attendance response. Tap Refresh to retry."); }
                    controls();
                }, error -> {
                    if (isDestroyed()) return;
                    emailDetails.setText("Email status could not be checked. Refresh to retry.");
                    status.setText("Attendance unavailable" + (error.networkResponse == null ? ". Check your connection."
                            : " (HTTP " + error.networkResponse.statusCode + ").") + " Tap Refresh to retry."); controls();
                });
        request.setTag(readTag); request.setShouldCache(false);
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    /** Read-only preflight; conflicts warn, but do not silently register or cancel other events. */
    private void checkScheduleBeforeJoining() {
        if(!ready||pending||attendance==null||!attendance.canJoin())return;
        checkingSchedule=true;pending=true;controls();status.setText("Checking your registered events for overlaps…");
        JsonObjectRequest request=new JsonObjectRequest(Request.Method.GET,
                BackendConfig.BASE_URL+"/users/"+userId+"/schedule/conflicts?eventId="+eventId,null,
                data -> {
                    if(isDestroyed())return;checkingSchedule=false;pending=false;controls();status.setText(attendance.summary());
                    StringBuilder warning=new StringBuilder();
                    org.json.JSONArray conflicts=data.optJSONArray("conflicts");
                    int count=conflicts==null?0:conflicts.length();
                    for(int i=0;i<count;i++) {
                        JSONObject row=conflicts.optJSONObject(i);if(row==null)continue;
                        warning.append("• ").append(row.optString("name","Registered event")).append("\n")
                            .append(EventSchedule.display(row.optString("startTime"))).append("\n\n");
                    }
                    org.json.JSONArray incomplete=data.optJSONArray("incompleteEvents");
                    boolean uncertain=!data.optBoolean("candidateComplete") || (incomplete!=null&&incomplete.length()>0);
                    if(uncertain)warning.append("Some event times are incomplete, so all overlaps cannot be checked.\n\n");
                    if(count==0&&!uncertain)warning.append("No overlaps were found with your current registered events.\n\n");
                    warning.append("Do you want to register for this event?");
                    showRegistrationConfirmation(count>0?"Schedule conflict":"Confirm registration",warning.toString());
                },error -> {
                    if(isDestroyed())return;checkingSchedule=false;pending=false;controls();status.setText(attendance.summary());
                    showRegistrationConfirmation("Schedule check unavailable", "Your schedule could not be checked. You can go back and retry, or register without checking for overlaps.");
                });
        request.setShouldCache(false);request.setTag(readTag);
        request.setRetryPolicy(new DefaultRetryPolicy(10000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    private void showRegistrationConfirmation(String title,String message) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setNegativeButton("Go back",null)
                .setNeutralButton("My Schedule",(d,w)->startActivity(new android.content.Intent(this,MyScheduleActivity.class).putExtra("userId",userId)))
                .setPositiveButton("Register",(d,w)->change(Request.Method.POST)).show();
    }
    private void change(int method) {
        if (pending || !ready || attendance == null) return;
        if (method == Request.Method.POST && !attendance.canJoin()) return;
        if (method == Request.Method.DELETE && !attendance.going) return;
        pending = true; controls(); summaryLoaded(false); status.setText("Updating your RSVP…");
        StringRequest request = new StringRequest(method, base() + "/" + userId,
                body -> { if (!isDestroyed()) { pending = false; load(); } }, error -> {
                    if (isDestroyed()) return;
                    pending = false; ready = false; controls();
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    status.setText(code == 0 ? "No response. Your RSVP may have changed; refresh before retrying."
                            : code == 409 ? "The event is full or canceled. Refresh to check attendance."
                            : "RSVP request failed (HTTP " + code + "). Refresh before retrying.");
                });
        request.setShouldCache(false); request.setRetryPolicy(new DefaultRetryPolicy(15000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    private void buildEmailPanel() {
        com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(this);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1,-2);
        int gap = Math.round(12 * getResources().getDisplayMetrics().density);
        layout.setMargins(0,gap,0,gap);card.setLayoutParams(layout);card.setRadius(gap);
        card.setCardBackgroundColor(android.graphics.Color.WHITE);
        card.setStrokeColor(getColor(R.color.isu_gold));card.setStrokeWidth(2);
        LinearLayout content = new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(gap,gap,gap,gap);card.addView(content);page.addView(card);
        emailHeading = new TextView(this);emailHeading.setText("Registration & email updates");
        emailHeading.setTextSize(20);emailHeading.setTextColor(getColor(R.color.isu_cardinal));content.addView(emailHeading);
        emailDetails = new TextView(this);emailDetails.setTextSize(15);emailDetails.setPadding(0,gap,0,gap);
        emailDetails.setTextColor(android.graphics.Color.DKGRAY);emailDetails.setAccessibilityLiveRegion(1);content.addView(emailDetails);
        reminderEmails = new CheckBox(this);reminderEmails.setText("Email me a reminder 24 hours before this event");
        reminderEmails.setMinHeight(Math.round(48 * getResources().getDisplayMetrics().density));
        reminderEmails.setTextColor(android.graphics.Color.DKGRAY);content.addView(reminderEmails);
        reminderEmails.setOnCheckedChangeListener((button,checked) -> {
            if(!bindingEmailPreferences && ready && !pending && supportsEmailPreferences && attendance != null && attendance.going)
                saveReminderPreference(checked);
        });
    }
    private void renderEmailPanel(JSONObject data) {
        supportsEmailPreferences = data.optBoolean("emailPreferencesSupported",false);
        bindingEmailPreferences = true;
        reminderEmails.setChecked(data.optBoolean("reminderEnabled",true));
        bindingEmailPreferences = false;
        reminderEmails.setVisibility(supportsEmailPreferences && attendance.going ? View.VISIBLE : View.GONE);
        if(!attendance.going) {
            emailHeading.setText("Registration & email updates");
            emailDetails.setText(attendance.cancelled ? "This event is cancelled. No registration reminder will be sent."
                    : "Register for this event to view your confirmation and reminder status. Emails use the address in your profile.");
            return;
        }
        emailHeading.setText("You're registered");
        String name = data.optString("eventName","");
        String location = data.optString("eventLocation","");
        String time = data.optString("eventStartTime","");
        String details = name.isEmpty() ? "" : name + "\n" + location + "\n" + EventSchedule.display(time)
                + " (" + data.optString("eventTimeZone","America/Chicago") + ")\n\n";
        emailDetails.setText(details + EventEmailStatus.confirmation(data.optString("confirmationEmailStatus"))
                + "\n\n" + EventEmailStatus.reminder(data.optString("reminderEmailStatus"))
                + "\n\nEmails use your profile address. Refresh attendance to check delivery status.");
    }
    private void saveReminderPreference(boolean enabled) {
        pending = true; controls();
        emailDetails.setText("Saving your reminder preference…");
        JSONObject body = new JSONObject();
        try {body.put("reminderEnabled",enabled);} catch(Exception impossible) {pending=false;load();return;}
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.PUT,base()+"/"+userId+"/email-preferences",body,
                response -> {if(!isDestroyed()){pending=false;load();}},
                error -> {if(!isDestroyed()) {
                    pending=false;ready=false;controls();
                    emailDetails.setText("Could not confirm your reminder preference. Tap Refresh attendance before retrying.");
                }});
        request.setShouldCache(false);request.setRetryPolicy(new DefaultRetryPolicy(15000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    protected Button addButton(String text, Runnable action) {
        Button button = new Button(this); button.setText(text); page.addView(button); button.setOnClickListener(v -> action.run()); return button;
    }
    protected TextView label(String text, int size) {
        TextView label = new TextView(this); label.setText(text); label.setTextSize(size); page.addView(label); return label;
    }
    private void loadAttendees() {
        if (!ready || pending || !mayViewAttendees) return;
        attendees.setEnabled(false);
        JsonArrayRequest request = new JsonArrayRequest(Request.Method.GET, base() + "?requesterId=" + userId, null,
                rows -> {
                    if (isDestroyed()) return;
                    attendees.setEnabled(mayViewAttendees);
                    List<JSONObject> people = new ArrayList<>();
                    try { for (int i = 0; i < rows.length(); i++) people.add(rows.getJSONObject(i)); }
                    catch (Exception e) { status.setText("Invalid attendee response. Refresh to retry."); return; }
                    people.sort((a,b) -> a.optString("name").compareToIgnoreCase(b.optString("name")));
                    showAttendees(people);
                }, error -> {
                    if (isDestroyed()) return;
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    if (code == 403 || code == 401) summaryLoaded(false); else attendees.setEnabled(mayViewAttendees);
                    status.setText(code == 403 || code == 401 ? "The server denied access to attendees."
                            : "Attendees could not be loaded. Refresh and try again.");
                });
        request.setTag(readTag); request.setShouldCache(false);
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    private void showAttendees(List<JSONObject> people) {
        LinearLayout container = new LinearLayout(this); container.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density); container.setPadding(pad,pad,pad,pad);
        EditText search = new EditText(this); search.setHint("Search attendee names"); search.setSingleLine(true); container.addView(search);
        TextView results = new TextView(this); container.addView(results);
        ScrollView scroll = new ScrollView(this); scroll.addView(container);
        Runnable render = () -> {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            StringBuilder text = new StringBuilder(); int shown = 0;
            for (JSONObject person : people) {
                String name = person.optString("name", "Unnamed attendee");
                if (!name.toLowerCase(Locale.ROOT).contains(query)) continue;
                shown++; text.append(name).append("\nRSVP: ").append(person.optString("rsvpAt", "Not provided")).append("\n\n");
            }
            results.setText("Showing " + shown + " of " + people.size() + " attendees\n\n" + text);
        };
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) { }
            public void onTextChanged(CharSequence s,int st,int before,int count) { render.run(); }
            public void afterTextChanged(Editable e) { }
        });
        render.run();
        new AlertDialog.Builder(this).setTitle("Event attendees").setView(scroll).setPositiveButton("Close",null).show();
    }
}

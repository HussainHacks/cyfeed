package com.example.androidexample;

import android.os.Bundle;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import java.util.Calendar;
import android.text.InputType;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import com.android.volley.Request;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import org.json.JSONException;

/** Remote event details and create/update/delete form. */
public class EventEditorActivity extends AppCompatActivity {
    private EditText name, category, location, capacity;
    private Button save, delete, edit;
    private Button schedule, endSchedule;
    private String startTime = "", endTime = "";
    private Button cancel;
    private int userId;
    private boolean manager, cancelled;
    private boolean uncertainWrite;
    private final Object reads = new Object();
    private Bundle draft;
    private TextView status;
    private TextView organization;
    private long id;
    private boolean pending, loaded, details;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getLongExtra(HomeActivity.EXTRA_EVENT_ID, -1);
        userId = getIntent().getIntExtra("userId", -1);
        details = getIntent().getBooleanExtra("details", false);
        draft = state;
        if (state != null) { details = state.getBoolean("details", details); uncertainWrite = state.getBoolean("writeInFlight"); }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(ContextCompat.getColor(this, R.color.isu_cream));
        LinearLayout form = new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(24 * getResources().getDisplayMetrics().density);
        form.setPadding(p,p,p,p); scroll.addView(form); setContentView(scroll); AppInsets.apply(this);
        TextView title = new TextView(this); title.setText(id > 0 ? "Campus event details" : "Create campus event");
        title.setTextSize(28); title.setTextColor(ContextCompat.getColor(this,R.color.isu_cardinal)); form.addView(title);
        name = field(form,"Event name",InputType.TYPE_CLASS_TEXT);
        category = field(form,"Category",InputType.TYPE_CLASS_TEXT);
        location = field(form,"Location",InputType.TYPE_CLASS_TEXT);
        capacity = field(form,"Capacity (0 for open attendance)",InputType.TYPE_CLASS_NUMBER);
        schedule = button(form, "Choose event date and start time");
        endSchedule = button(form,"Choose event end date and time");
        endSchedule.setOnClickListener(v -> chooseEndSchedule());
        organization = new TextView(this); organization.setText("Organization: not linked"); form.addView(organization);
        schedule.setOnClickListener(v -> chooseSchedule());
        edit = button(form,"Edit event"); save = button(form,id > 0 ? "Save changes" : "Create event");
        delete = button(form,"Delete event"); Button back = button(form,"Back to events / Cancel");
        cancel = button(form,"Cancel event (keep record)");
        Button rsvp = button(form,"Attendance & my RSVP");
        rsvp.setVisibility(id > 0 && userId > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        rsvp.setOnClickListener(v -> {
            if (pending) return;
            android.content.Intent intent = new android.content.Intent(this, EventRsvpActivity.class);
            intent.putExtra(HomeActivity.EXTRA_EVENT_ID, id); intent.putExtra("userId", userId); startActivity(intent);
        });
        Button addToCalendar = button(form, "Add to calendar");
        addToCalendar.setVisibility(id > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        addToCalendar.setOnClickListener(v -> startActivity(new android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                android.net.Uri.parse(BackendConfig.BASE_URL + "/events/" + id + "/google-calendar"))));
        cancel.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Cancel this event?")
                .setMessage("Keep the event record but mark it canceled. Connected clients may receive a cancellation notification.")
                .setNegativeButton("Keep event", null).setPositiveButton("Cancel event", (d,w) -> cancelEvent()).show());
        edit.setVisibility(id > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        delete.setVisibility(id > 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        status = new TextView(this); status.setAccessibilityLiveRegion(1); form.addView(status);
        back.setOnClickListener(v -> { if (!pending) finish(); });
        edit.setOnClickListener(v -> { details = false; controls(); });
        save.setOnClickListener(v -> submit());
        delete.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Delete event?")
                .setMessage("This permanently deletes this event. It cannot be undone.")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w) -> remove()).show());
        loaded = id <= 0 && !details;
        if (id <= 0) restoreDraft();
        controls();
        if (userId > 0) {
            JsonObjectRequest role = new JsonObjectRequest(Request.Method.GET, Const.URL_USERS + "/" + userId, null,
                    user -> { manager = EventPermissions.manages(user.optString("role")); controls(); },
                    error -> { manager = false; controls(); status.setText("Could not verify management permissions. Viewing only."); });
            role.setShouldCache(false);
            role.setTag(reads);
            VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(role);
        }
        if (details && id <= 0) { status.setText("Invalid event ID. Return and refresh events."); return; }
        if (id > 0) {
            status.setText("Loading event…");
            JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET,Const.URL_EVENTS+"/"+id,null,event -> {
                if (isDestroyed()) return;
                name.setText(event.optString("name")); category.setText(event.optString("category"));
                location.setText(event.optString("location")); capacity.setText(String.valueOf(event.optInt("capacity")));
                startTime = event.isNull("startTime") ? "" : event.optString("startTime", "");
                schedule.setText(EventSchedule.display(startTime));
                endTime = event.isNull("endTime") ? "" : event.optString("endTime", "");
                endSchedule.setText("Ends: " + EventSchedule.display(endTime));
                cancelled = event.optBoolean("cancelled");
                long orgId = event.optLong("orgId", -1);
                if (orgId > 0) {
                    organization.setText("Organization #" + orgId);
                    JsonObjectRequest org = new JsonObjectRequest(Request.Method.GET, BackendConfig.BASE_URL + "/orgs/" + orgId, null,
                            row -> organization.setText("Organization: " + row.optString("name", "#" + orgId)),
                            error -> organization.setText("Organization #" + orgId + " (details unavailable)"));
                    org.setShouldCache(false);
                    org.setTag(reads);
                    VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(org);
                }
                restoreDraft();
                loaded = true; status.setText(uncertainWrite ? "A previous write may have saved. Return to the list and verify before editing again."
                        : cancelled ? "This event is canceled." : ""); controls();
            },error -> status.setText("Could not load event. Return and refresh; it may no longer exist."));
            req.setShouldCache(false); req.setTag(reads);
            VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
        }
        if (uncertainWrite) status.setText("A previous write may have saved. Return to the event list and verify before retrying.");
    }
    private EditText field(LinearLayout form,String label,int type) {
        TextView text = new TextView(this); text.setText(label); form.addView(text);
        EditText input = new EditText(this); input.setHint(label); input.setInputType(type); form.addView(input); return input;
    }
    private Button button(LinearLayout form,String label) {
        Button b = new Button(this); b.setText(label);
        b.setBackgroundTintList(ContextCompat.getColorStateList(this,R.color.isu_cardinal));
        b.setTextColor(ContextCompat.getColor(this,R.color.white)); form.addView(b); return b;
    }
    private void controls() {
        boolean enabled = loaded && !pending && !uncertainWrite;
        for (EditText input : new EditText[]{name,category,location,capacity}) input.setEnabled(enabled && !details && manager && !cancelled);
        schedule.setEnabled(enabled && !details && manager && !cancelled);
        endSchedule.setEnabled(enabled && !details && manager && !cancelled);
        save.setEnabled(enabled && !details && manager && !cancelled); edit.setEnabled(enabled && !cancelled); delete.setEnabled(enabled);
        save.setVisibility(details || !manager || cancelled ? android.view.View.GONE : android.view.View.VISIBLE);
        edit.setVisibility(id > 0 && manager && !cancelled ? android.view.View.VISIBLE : android.view.View.GONE);
        delete.setVisibility(id > 0 && manager ? android.view.View.VISIBLE : android.view.View.GONE);
        cancel.setVisibility(id > 0 && manager && !cancelled ? android.view.View.VISIBLE : android.view.View.GONE);
        cancel.setEnabled(enabled);
    }
    private void submit() {
        if (pending || !loaded || !manager || cancelled || uncertainWrite) return;
        String n=name.getText().toString().trim(), c=category.getText().toString().trim(), l=location.getText().toString().trim();
        int count;
        try { count=Integer.parseInt(capacity.getText().toString().trim()); }
        catch (NumberFormatException e) { status.setText("Enter a valid whole-number capacity."); return; }
        if(n.isEmpty() || c.isEmpty() || l.isEmpty() || count<0) { status.setText("Complete all fields; capacity must be zero or greater."); return; }
        if (!EventSchedule.valid(startTime)) { status.setText("Choose a valid event date and start time."); return; }
        if ((id<=0 || !endTime.isEmpty()) && (!EventSchedule.valid(endTime) || PersonalSchedule.compare(startTime,endTime)>=0)) {
            status.setText("Choose an end date/time after the event start so attendees can check schedule conflicts."); return;
        }
        JSONObject body = new JSONObject();
        try { body.put("name",n); body.put("category",c); body.put("location",l); body.put("capacity",count); body.put("startTime",startTime); body.put("endTime",endTime.isEmpty()?JSONObject.NULL:endTime); }
        catch(JSONException e) { status.setText("Could not prepare event."); return; }
        pending=true; controls(); status.setText("Saving event…");
        JsonObjectRequest req = new JsonObjectRequest(id>0 ? Request.Method.PUT : Request.Method.POST,
                Const.URL_EVENTS+(id>0 ? "/"+id : ""),body,response -> {
                    if (isDestroyed()) return;
                    if (!startTime.equals(response.optString("startTime"))
                            && !startTime.substring(0,16).equals(response.optString("startTime").length() >= 16
                            ? response.optString("startTime").substring(0,16) : "")) {
                        pending = false; controls();
                        status.setText("The server responded, but the chosen start time was not saved. Other fields may have saved. Ask the backend teammate to fix start-time updates.");
                        return;
                    }
                    if (!endTime.isEmpty() && (!EventSchedule.valid(response.optString("endTime"))
                            || PersonalSchedule.compare(endTime,response.optString("endTime"))!=0)) {
                        pending=false;controls();status.setText("The end time was not confirmed by the server. Return to the list and verify before retrying.");return;
                    }
                    Toast.makeText(this,"Event saved.",Toast.LENGTH_SHORT).show(); finish();
                },error -> failure(error));
        req.setRetryPolicy(new DefaultRetryPolicy(15000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }
    private void remove() {
        if(pending || !loaded || id<=0 || !manager || uncertainWrite) return;
        pending=true; controls(); status.setText("Deleting event…");
        StringRequest req = new StringRequest(Request.Method.DELETE,Const.URL_EVENTS+"/"+id,response -> finish(),error -> failure(error));
        req.setRetryPolicy(new DefaultRetryPolicy(15000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }
    private void failure(com.android.volley.VolleyError error) {
        if (isDestroyed()) return;
        uncertainWrite = error.networkResponse == null;
        pending=false; controls();
        status.setText(error.networkResponse==null ? "No response. Check the event list before retrying; your change may have succeeded."
                : "Request failed (HTTP "+error.networkResponse.statusCode+").");
    }
    private void chooseSchedule() {
        Calendar now = Calendar.getInstance();
        new DatePickerDialog(this, (date, year, month, day) -> new TimePickerDialog(this, (time, hour, minute) -> {
            startTime = EventSchedule.value(year, month + 1, day, hour, minute);
            schedule.setText(EventSchedule.display(startTime));
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show(),
                now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
    }
    private void chooseEndSchedule() {
        Calendar now=Calendar.getInstance();
        new DatePickerDialog(this,(date,year,month,day) -> new TimePickerDialog(this,(time,hour,minute) -> {
            endTime=EventSchedule.value(year,month+1,day,hour,minute);
            endSchedule.setText("Ends: "+EventSchedule.display(endTime));
        },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),false).show(),
                now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();
    }
    private void cancelEvent() {
        if (pending || !loaded || !manager || cancelled || id <= 0 || uncertainWrite) return;
        pending = true; controls(); status.setText("Canceling event…");
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.PUT, Const.URL_EVENTS + "/" + id + "/cancel",
                new JSONObject(), event -> {
                    if (isDestroyed()) return;
                    pending = false; cancelled = event.optBoolean("cancelled"); controls();
                    status.setText(cancelled ? "Event canceled. The event record is preserved." : "The server did not confirm cancellation. Refresh before retrying.");
                }, this::failure);
        request.setRetryPolicy(new DefaultRetryPolicy(15000,0,1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    private void restoreDraft() {
        if (draft == null || uncertainWrite || !draft.getBoolean("hasDraft")) return;
        name.setText(draft.getString("draftName", name.getText().toString()));
        category.setText(draft.getString("draftCategory", category.getText().toString()));
        location.setText(draft.getString("draftLocation", location.getText().toString()));
        capacity.setText(draft.getString("draftCapacity", capacity.getText().toString()));
        startTime = draft.getString("draftStart", startTime);
        schedule.setText(EventSchedule.display(startTime));
        endTime=draft.getString("draftEnd",endTime);endSchedule.setText("Ends: "+EventSchedule.display(endTime));draft=null;
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("draftName", name.getText().toString()); out.putString("draftCategory", category.getText().toString());
        out.putString("draftLocation", location.getText().toString()); out.putString("draftCapacity", capacity.getText().toString());
        out.putString("draftEnd",endTime); out.putString("draftStart", startTime); out.putBoolean("details", details);
        out.putBoolean("hasDraft", loaded);
        out.putBoolean("writeInFlight", pending || uncertainWrite); super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy() {
        VolleySingleton.getInstance(getApplicationContext()).getRequestQueue().cancelAll(reads); super.onDestroy();
    }
}

package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import com.google.android.material.card.MaterialCardView;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import org.json.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Registered-event calendar with agenda, incomplete-time labels and conflict badges. */
public class MyScheduleActivity extends AppCompatActivity {
    private final List<PersonalSchedule.Entry> events=new ArrayList<>();
    private final Object reads=new Object();
    private LinearLayout agenda;
    private TextView status;
    private Spinner filter;
    private Button refresh;
    private int userId;
    private String day;
    private boolean loading;
    private boolean stale;
    private boolean hasLoaded;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        userId=getIntent().getIntExtra("userId",-1);
        if(userId<=0){finish();return;}
        day=saved==null ? campusToday() : saved.getString("day");
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(getColor(R.color.isu_cream));
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(20),dp(20),dp(20),dp(24));scroll.addView(page);setContentView(scroll);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(scroll,(v,insets)-> {
            var bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            scroll.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(scroll);
        action(page,"Back to events",()->finish());
        TextView title=text(page,"My Schedule",30);title.setTypeface(null,Typeface.BOLD);title.setTextColor(getColor(R.color.isu_cardinal));
        text(page,"Your registrations, one plan. All times are campus time (America/Chicago).",15);
        CalendarView calendar=new CalendarView(this);calendar.setContentDescription("Select a day in your event calendar");page.addView(calendar);
        if(day!=null)try {calendar.setDate(new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).parse(day).getTime(),false,true);}catch(Exception ignored){}
        calendar.setOnDateChangeListener((v,year,month,date)->{day=String.format(Locale.ROOT,"%04d-%02d-%02d",year,month+1,date);render();});
        action(page,"Show all registrations",()->{day=null;filter.setSelection(0);render();});
        filter=new Spinner(this);filter.setContentDescription("Filter registered events");
        filter.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,
                new String[]{"All registrations","Upcoming / ongoing","Past events","Cancelled events","Incomplete times"}));
        page.addView(filter);if(saved!=null)filter.setSelection(saved.getInt("filter",0));
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> p,View v,int position,long id){render();}
            public void onNothingSelected(AdapterView<?> p){}
        });
        refresh=action(page,"Refresh my schedule",this::load);
        status=text(page,"Loading your registrations…",16);status.setAccessibilityLiveRegion(1);
        agenda=new LinearLayout(this);agenda.setOrientation(LinearLayout.VERTICAL);page.addView(agenda);
    }
    @Override protected void onResume(){super.onResume();load();}
    @Override protected void onStop(){VolleySingleton.getInstance(getApplicationContext()).getRequestQueue().cancelAll(reads);loading=false;super.onStop();}
    @Override protected void onSaveInstanceState(Bundle out){out.putString("day",day);out.putInt("filter",filter.getSelectedItemPosition());super.onSaveInstanceState(out);}
    private void load() {
        if(loading||status==null)return;
        loading=true;refresh.setEnabled(false);status.setText("Loading your registrations…");
        JsonObjectRequest request=new JsonObjectRequest(Request.Method.GET,
                BackendConfig.BASE_URL+"/users/"+userId+"/schedule",null,data->{
            if(isDestroyed())return;
            try {
                JSONArray rows=data.getJSONArray("events");List<PersonalSchedule.Entry> loaded=new ArrayList<>();
                for(int i=0;i<rows.length();i++){
                    JSONObject e=rows.getJSONObject(i);
                    loaded.add(new PersonalSchedule.Entry(e.getLong("id"),e.optString("name","Campus event"),
                        e.optString("location","Location not set"),e.optString("category",""),
                        e.isNull("startTime")?"":e.optString("startTime"),e.isNull("endTime")?"":e.optString("endTime"),e.optBoolean("cancelled")));
                }
                events.clear();events.addAll(PersonalSchedule.sorted(loaded));hasLoaded=true;stale=false;loading=false;refresh.setEnabled(true);render();
            }catch(Exception error){failed("Could not read your schedule. Tap Refresh to retry.");}
        },error->failed(events.isEmpty()?"Your schedule could not be loaded. Check your connection and retry.":
                "Refresh failed. Previously loaded registrations are shown; try again before making plans."));
        request.setTag(reads);request.setShouldCache(false);VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
    private void failed(String message){if(isDestroyed())return;loading=false;stale=true;refresh.setEnabled(true);status.setText(message);}
    private void render() {
        if(agenda==null||loading)return;
        agenda.removeAllViews();int shown=0;String now=campusNow();int mode=filter.getSelectedItemPosition();
        for(PersonalSchedule.Entry e:events){
            if(day!=null&&!PersonalSchedule.onDay(e,day))continue;
            boolean past=e.complete()&&PersonalSchedule.compare(e.end,now)<=0;
            if(mode==1&&!PersonalSchedule.upcoming(e,now))continue;
            if(mode==2&&!past)continue;if(mode==3&&!e.cancelled)continue;if(mode==4&&e.complete())continue;
            addCard(e);shown++;
        }
        if(stale&&!hasLoaded){status.setText("Schedule unavailable. Refresh to load your registrations.");return;}
        status.setText((stale?"Refresh failed — this view may be out of date. Retry before making plans.\n":"")+(events.isEmpty()?"No registrations yet. RSVP to an event to add it here.":
                (day==null?"All dates":day)+" · "+shown+" of "+events.size()+" registrations\n"
                +(shown==0?"No events match this view. Choose another day or Show all registrations.":
                "Overlap warnings compare confirmed time ranges. Missing times cannot be checked.")));
    }
    private void addCard(PersonalSchedule.Entry e){
        MaterialCardView card=new MaterialCardView(this);card.setCardBackgroundColor(android.graphics.Color.WHITE);card.setRadius(dp(16));
        var lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,dp(12),0,0);card.setLayoutParams(lp);
        List<PersonalSchedule.Entry> conflicts=PersonalSchedule.conflicts(e,events);
        card.setStrokeColor(getColor(!conflicts.isEmpty()?R.color.isu_cardinal:R.color.isu_gold));card.setStrokeWidth(dp(1));
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(16),dp(16),dp(16),dp(16));card.addView(content);agenda.addView(card);
        TextView name=text(content,e.name,22);name.setTypeface(null,Typeface.BOLD);
        text(content,e.category+" · "+e.location,15);
        text(content,"Starts: "+EventSchedule.display(e.start)+"\nEnds: "+EventSchedule.display(e.end),15);
        if(e.cancelled) text(content,"CANCELLED — this event does not block your schedule.",15).setTextColor(getColor(R.color.isu_cardinal));
        else if(!e.complete())text(content,"Incomplete time range — overlap checks are unavailable for this event.",15);
        if(!conflicts.isEmpty()){
            StringBuilder names=new StringBuilder("Schedule conflict with: ");for(var other:conflicts)names.append(other.name).append("; ");
            text(content,names.toString(),15).setTextColor(getColor(R.color.isu_cardinal));
        }
        action(content,"View event details",()->open(e,EventEditorActivity.class));
        action(content,"Manage my RSVP",()->open(e,EventRsvpActivity.class));
    }
    private void open(PersonalSchedule.Entry e,Class<?> activity){
        Intent intent=new Intent(this,activity);intent.putExtra("userId",userId);intent.putExtra(HomeActivity.EXTRA_EVENT_ID,e.id);
        intent.putExtra("details",true);startActivity(intent);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(LinearLayout page,String value,int size){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);
        t.setTextColor(android.graphics.Color.DKGRAY);t.setPadding(0,dp(6),0,dp(6));page.addView(t);return t;}
    private Button action(LinearLayout page,String value,Runnable run){Button b=new Button(this);b.setText(value);b.setMinHeight(dp(48));
        b.setBackgroundTintList(ContextCompat.getColorStateList(this,R.color.isu_cardinal));b.setTextColor(android.graphics.Color.WHITE);
        b.setOnClickListener(v->run.run());page.addView(b);return b;}
    private String campusToday(){return campusFormat("yyyy-MM-dd");}
    private String campusNow(){return campusFormat("yyyy-MM-dd'T'HH:mm:ss");}
    private String campusFormat(String pattern){SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.ROOT);f.setTimeZone(TimeZone.getTimeZone("America/Chicago"));return f.format(new Date());}
}

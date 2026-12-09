package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import java.net.URI;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Live in-app feed. No system notifications or remote history are claimed. */
public class EventNotificationsActivity extends AppCompatActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<EventNotification> feed = new ArrayList<>();
    private WebSocketClient socket;
    private TextView status, count;
    private LinearLayout cards;
    private EditText query;
    private Spinner filter;
    private boolean active;
    private int userId, generation, retryAttempt;
    private Runnable retry;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        userId = getIntent().getIntExtra("userId", -1);
        if (userId <= 0) { finish(); return; }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setClipToPadding(false);
        scroll.setBackgroundColor(getColor(R.color.isu_cream));
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
        });
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page); setContentView(scroll); ViewCompat.requestApplyInsets(scroll);
        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(24),dp(12),dp(24),dp(28));
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{getColor(R.color.isu_cardinal_dark),getColor(R.color.isu_cardinal)});
        gradient.setCornerRadii(new float[]{0,0,0,0,dp(28),dp(28),dp(28),dp(28)});
        header.setBackground(gradient); page.addView(header);
        Button back = actionButton(header, "‹  Back to events", this::finish, 2);
        back.setTextColor(Color.WHITE); back.setGravity(Gravity.START | Gravity.CENTER_VERTICAL); back.setPadding(0,0,0,0);
        TextView eyebrow = text(header, "CYFEED  /  LIVE ON CAMPUS", 11);
        eyebrow.setTextColor(getColor(R.color.isu_gold)); eyebrow.setLetterSpacing(0.12f);
        eyebrow.setTypeface(null,Typeface.BOLD); eyebrow.setPadding(0,dp(12),0,dp(10));
        TextView title = text(header, "Stay in the loop.", 32);
        title.setTypeface(null,Typeface.BOLD); title.setTextColor(Color.WHITE);
        ViewCompat.setAccessibilityHeading(title,true);
        TextView subtitle = text(header, "Campus moments. As they happen.", 15);
        subtitle.setTextColor(Color.WHITE); subtitle.setPadding(0,dp(10),0,0);

        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(22),dp(20),dp(24)); page.addView(content);
        LinearLayout connection = surface(content,18,16);
        TextView connectionTitle = text(connection,"LIVE EVENT NOTIFICATIONS",11);
        connectionTitle.setTypeface(null,Typeface.BOLD); connectionTitle.setLetterSpacing(0.08f);
        connectionTitle.setTextColor(getColor(R.color.isu_cardinal));
        status = text(connection, "Not connected", 15);
        status.setPadding(0,dp(10),0,0); status.setTextColor(getColor(R.color.isu_cardinal_dark));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        actionButton(connection, "Reconnect", () -> { retryAttempt = 0; connect(); }, 1);

        TextView feedTitle = text(content,"Your live updates",23);
        feedTitle.setTypeface(null,Typeface.BOLD); feedTitle.setTextColor(getColor(R.color.isu_cardinal_dark));
        feedTitle.setPadding(0,dp(6),0,dp(14)); ViewCompat.setAccessibilityHeading(feedTitle,true);
        LinearLayout tools = surface(content,18,16);
        query = new EditText(this); query.setSingleLine(true); query.setTextSize(15);
        query.setHint("Search received messages"); query.setContentDescription("Search received messages");
        query.setTextColor(getColor(R.color.cyfeed_text)); query.setHintTextColor(Color.rgb(114,105,100));
        query.setMinHeight(dp(52)); query.setPadding(dp(14),0,dp(14),0);
        query.setBackground(shape(Color.rgb(250,247,240),Color.rgb(231,223,209),12));
        tools.addView(query,new LinearLayout.LayoutParams(-1,-2));
        TextView filterTitle = text(tools,"UPDATE TYPE",11);
        filterTitle.setTypeface(null,Typeface.BOLD); filterTitle.setTextColor(Color.rgb(114,105,100)); filterTitle.setPadding(0,dp(14),0,0);
        filter = new Spinner(this);
        filter.setContentDescription("Filter notification type"); filter.setMinimumHeight(dp(48));
        filter.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.isu_cardinal_dark)));
        filter.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"All updates", "New events", "Starting soon", "Canceled events"}));
        tools.addView(filter,new LinearLayout.LayoutParams(-1,-2));
        count = text(content, "", 13);
        count.setTextColor(Color.rgb(100,91,84)); count.setPadding(dp(2),0,dp(2),dp(12));
        cards = new LinearLayout(this); cards.setOrientation(LinearLayout.VERTICAL); content.addView(cards);
        actionButton(content, "Clear this session’s messages", () -> new AlertDialog.Builder(this)
                .setMessage("Clear this screen's messages? This does not delete anything on the server.")
                .setNegativeButton("Cancel", null).setPositiveButton("Clear", (d, w) -> { feed.clear(); render(); }).show(), 2);
        TextView sessionNote = text(content,"Updates arrive while this screen is open. This session holds up to 100 messages. "
                + "Server history and missed updates are not recovered.",12);
        sessionNote.setTextColor(Color.rgb(100,91,84)); sessionNote.setPadding(dp(4),dp(10),dp(4),0);
        if (state != null && state.getInt("userId") == userId) {
            try {
                JSONArray messages = new JSONArray(state.getString("feed", "[]"));
                for (int i = 0; i < Math.min(messages.length(), 100); i++) {
                    try { feed.add(EventNotification.parse(messages.getJSONObject(i).toString())); }
                    catch (Exception ignored) { /* Skip an invalid restored item. */ }
                }
            } catch (Exception ignored) { }
            query.setText(state.getString("query", ""));
            filter.setSelection(state.getInt("filter", 0));
        }
        query.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            public void onTextChanged(CharSequence s, int st, int before, int c) { render(); }
            public void afterTextChanged(Editable e) { }
        });
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) { render(); }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        render();
    }

    @Override protected void onStart() {
        super.onStart(); if (userId > 0) { active = true; retryAttempt = 0; connect(); }
    }
    @Override protected void onStop() {
        active = false; generation++;
        if (retry != null) handler.removeCallbacks(retry);
        if (socket != null) { socket.close(); socket = null; }
        super.onStop();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        JSONArray rows = new JSONArray();
        for (EventNotification item : feed) { try { rows.put(item.toJson()); } catch (Exception ignored) { } }
        out.putString("feed", rows.toString()); out.putInt("userId", userId);
        out.putString("query", query.getText().toString()); out.putInt("filter", filter.getSelectedItemPosition());
        super.onSaveInstanceState(out);
    }

    private void connect() {
        if (!active) return;
        if (retry != null) { handler.removeCallbacks(retry); retry = null; }
        int attempt = ++generation;
        if (socket != null) socket.close();
        status.setText("Connecting…");
        final URI endpoint;
        try { endpoint = NotificationEndpoint.forUser(BackendConfig.BASE_URL, userId); }
        catch (IllegalArgumentException e) { status.setText("Invalid notification server configuration."); return; }
        socket = new WebSocketClient(endpoint) {
            @Override public void onOpen(ServerHandshake handshake) { deliver(attempt, () -> {
                if (retry != null) { handler.removeCallbacks(retry); retry = null; }
                retryAttempt = 0; status.setText("Connected · listening for event updates");
            }); }
            @Override public void onMessage(String message) { deliver(attempt, () -> receive(message)); }
            @Override public void onClose(int code, String reason, boolean remote) { deliver(attempt, () -> reconnectLater(attempt)); }
            @Override public void onError(Exception error) { deliver(attempt, () -> reconnectLater(attempt)); }
        };
        socket.setConnectionLostTimeout(30);
        try { socket.connect(); } catch (RuntimeException e) { reconnectLater(attempt); }
    }
    private void deliver(int attempt, Runnable work) {
        handler.post(() -> { if (active && generation == attempt) work.run(); });
    }
    private void reconnectLater(int attempt) {
        if (!active || generation != attempt || retry != null) return;
        long delay = Math.min(30000L, 1000L << Math.min(retryAttempt++, 5));
        status.setText("Disconnected · retrying in " + delay / 1000 + "s. Updates while disconnected may be missed.");
        retry = () -> { retry = null; if (active && generation == attempt) connect(); };
        handler.postDelayed(retry, delay);
    }
    private void receive(String message) {
        try {
            if (message.length() > 8192) throw new IllegalArgumentException("Oversize notification");
            EventNotification item = EventNotification.parse(message);
            for (EventNotification existing : feed) if (existing.key().equals(item.key())) return;
            feed.add(0, item);
            if (feed.size() > 100) feed.remove(feed.size() - 1);
            render();
        } catch (Exception e) {
            status.setText("Connected · received an unsupported notification; waiting for valid event updates.");
        }
    }
    private void render() {
        cards.removeAllViews(); int shown = 0;
        String search = query.getText().toString().trim().toLowerCase(Locale.ROOT);
        String[] types = {"", "NEW_EVENT", "EVENT_STARTING", "EVENT_CANCELLED"};
        String type = types[Math.max(0, filter.getSelectedItemPosition())];
        for (EventNotification item : feed) {
            if (!type.isEmpty() && !type.equals(item.type)) continue;
            if (!(item.name + " " + item.message).toLowerCase(Locale.ROOT).contains(search)) continue;
            shown++;
            LinearLayout card = surface(cards,20,18);
            boolean cancelled = "EVENT_CANCELLED".equals(item.type);
            TextView badge = text(card,item.title().toUpperCase(Locale.ROOT),11);
            badge.setTypeface(null,Typeface.BOLD); badge.setLetterSpacing(0.07f);
            badge.setTextColor(cancelled ? Color.WHITE : getColor(R.color.isu_cardinal_dark));
            badge.setPadding(dp(10),dp(7),dp(10),dp(7));
            badge.setBackground(shape(cancelled ? getColor(R.color.isu_cardinal_dark)
                    : getColor(R.color.isu_gold),Color.TRANSPARENT,20));
            badge.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            TextView heading = text(card,item.name,21); heading.setTypeface(null,Typeface.BOLD);
            heading.setPadding(0,dp(14),0,dp(8)); ViewCompat.setAccessibilityHeading(heading,true);
            TextView message = text(card,item.message,15); message.setTextColor(Color.rgb(82,74,69));
            TextView timestamp = text(card,"Received " + DateFormat.getDateTimeInstance().format(new java.util.Date(item.receivedAt)),12);
            timestamp.setTextColor(Color.rgb(114,105,100)); timestamp.setPadding(0,dp(12),0,dp(4));
            actionButton(card, "View event  →", () -> {
                Intent event = new Intent(this, EventEditorActivity.class);
                event.putExtra(HomeActivity.EXTRA_EVENT_ID, item.eventId); event.putExtra("details", true);
                event.putExtra("userId", userId);
                startActivity(event);
            }, 0);
        }
        if (shown == 0) {
            LinearLayout empty = surface(cards,20,24);
            TextView symbol = text(empty,"○",40); symbol.setGravity(Gravity.CENTER);
            symbol.setTextColor(getColor(R.color.isu_cardinal)); symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            TextView title = text(empty,feed.isEmpty() ? "Your updates start here" : "No matching updates",20);
            title.setGravity(Gravity.CENTER); title.setTypeface(null,Typeface.BOLD); title.setPadding(0,dp(8),0,dp(10));
            TextView help = text(empty,feed.isEmpty()
                    ? "New events, start reminders, and cancellations will appear here when received."
                    : "Try another search or choose All updates.",14);
            help.setGravity(Gravity.CENTER); help.setTextColor(Color.rgb(100,91,84));
        }
        count.setText("Showing " + shown + " of " + feed.size() + " session messages"
                + (shown == 0 ? "\nNo matching updates yet." : ""));
    }
    private TextView text(LinearLayout parent, String value, int size) {
        TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(getColor(R.color.cyfeed_text)); parent.addView(view); return view;
    }
    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable shape = new GradientDrawable(); shape.setColor(fill); shape.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) shape.setStroke(dp(1),stroke);
        return shape;
    }
    private LinearLayout surface(LinearLayout parent, int radius, int padding) {
        LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        view.setBackground(shape(Color.WHITE,Color.rgb(236,226,208),radius)); view.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(dp(1),dp(1),dp(1),dp(14)); parent.addView(view,params); return view;
    }
    private Button actionButton(LinearLayout parent, String value, Runnable action, int style) {
        Button button = new Button(this); button.setText(value); button.setAllCaps(false); button.setTextSize(14);
        button.setTypeface(null,Typeface.BOLD); button.setMinHeight(dp(48)); button.setMinimumHeight(dp(48));
        button.setPadding(dp(14),0,dp(14),0);
        int fill = style == 0 ? getColor(R.color.isu_cardinal) : style == 1 ? getColor(R.color.isu_gold) : Color.TRANSPARENT;
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x227A0C1E),shape(fill,Color.TRANSPARENT,12),shape(Color.WHITE,Color.TRANSPARENT,12)));
        button.setTextColor(style == 0 ? Color.WHITE : getColor(R.color.isu_cardinal_dark));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2); params.setMargins(0,dp(8),0,0);
        parent.addView(button,params); button.setOnClickListener(v -> action.run()); return button;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}

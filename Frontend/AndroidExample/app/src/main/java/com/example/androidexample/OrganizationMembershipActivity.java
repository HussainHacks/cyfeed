package com.example.androidexample;

import android.os.Bundle;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Organization membership UI. API contract: docs/organization-membership-api.md. */
public class OrganizationMembershipActivity extends AppCompatActivity {
    private final Object reads = new Object();
    private final List<JSONObject> items = new ArrayList<>();
    private LinearLayout page, cards, content;
    private TextView status;
    private EditText search;
    private CheckBox mine;
    private Spinner order;
    private int userId;
    private long orgId;
    private String orgName = "", myRole = "";
    private boolean busy, ready;
    private String loadError = "", readError = "", loadWarning = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        userId = getIntent().getIntExtra("userId", -1);
        if (userId <= 0) { finish(); return; }
        if (state != null) {
            orgId = state.getLong("orgId");
            orgName = state.getString("orgName", "");
        }
        build();
        if (state != null) {
            search.setText(state.getString("query", ""));
            mine.setChecked(state.getBoolean("filter"));
            order.setSelection(state.getInt("order"));
        }
    }

    @Override protected void onStart() { super.onStart(); load(); }
    @Override protected void onStop() {
        VolleySingleton.getInstance(this).getRequestQueue().cancelAll(reads);
        super.onStop();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putLong("orgId", orgId); out.putString("orgName", orgName);
        out.putString("query", search.getText().toString());
        out.putBoolean("filter", mine.isChecked());
        out.putInt("order", order.getSelectedItemPosition());
        super.onSaveInstanceState(out);
    }

    private void build() {
        cards = null;
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(getColor(R.color.isu_cream));
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page); setContentView(scroll);
        ViewCompat.requestApplyInsets(scroll);

        LinearLayout header = new LinearLayout(this); header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(24), dp(12), dp(24), dp(28));
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{getColor(R.color.isu_cardinal_dark), getColor(R.color.isu_cardinal)});
        gradient.setCornerRadii(new float[]{0,0,0,0,dp(28),dp(28),dp(28),dp(28)});
        header.setBackground(gradient); page.addView(header);
        Button back = actionButton(header, orgId == 0 ? "‹  Back to events" : "‹  All organizations", () -> {
            if (busy) return;
            if (orgId == 0) finish(); else { orgId = 0; build(); load(); }
        }, 2);
        back.setTextColor(Color.WHITE); back.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        back.setPadding(0, 0, 0, 0);
        TextView eyebrow = label(header, "CYFEED  /  CAMPUS COMMUNITY", 11);
        eyebrow.setTextColor(getColor(R.color.isu_gold)); eyebrow.setLetterSpacing(0.12f);
        eyebrow.setTypeface(null, Typeface.BOLD); eyebrow.setPadding(0, dp(12), 0, dp(10));
        TextView title = label(header, orgId == 0 ? "Find your people." : orgName, orgId == 0 ? 32 : 28);
        title.setTextColor(Color.WHITE); title.setTypeface(null, Typeface.BOLD);
        ViewCompat.setAccessibilityHeading(title, true);
        TextView subtitle = label(header, orgId == 0
                ? "Explore organizations. Make campus your own."
                : "Your community, connected.", 15);
        subtitle.setTextColor(Color.WHITE); subtitle.setPadding(0, dp(10), 0, 0);

        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(22), dp(20), dp(24)); page.addView(content);
        TextView section = label(content, orgId == 0 ? "Organizations" : "Members & roles", 23);
        section.setTypeface(null, Typeface.BOLD); section.setTextColor(getColor(R.color.isu_cardinal_dark));
        ViewCompat.setAccessibilityHeading(section, true);
        TextView hint = label(content, orgId == 0 ? "Discover a place to belong." : "Get to know the people in your organization.", 14);
        hint.setTextColor(Color.rgb(100, 91, 84)); hint.setPadding(0, dp(5), 0, dp(18));

        LinearLayout tools = surface(content, 18, 16);
        search = new EditText(this);
        search.setSingleLine(true); search.setTextSize(15);
        search.setTextColor(getColor(R.color.cyfeed_text)); search.setHintTextColor(Color.rgb(114,105,100));
        search.setHint(orgId == 0 ? "Search organizations" : "Search members by name");
        search.setContentDescription(search.getHint());
        search.setMinHeight(dp(52)); search.setPadding(dp(14), 0, dp(14), 0);
        search.setBackground(shape(Color.rgb(250,247,240), Color.rgb(231,223,209), 12));
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        tools.addView(search, new LinearLayout.LayoutParams(-1, -2));
        mine = new CheckBox(this);
        mine.setText(orgId == 0 ? "My organizations only" : "Organizers only"); mine.setTextSize(14);
        mine.setTextColor(getColor(R.color.isu_cardinal_dark));
        mine.setButtonTintList(ColorStateList.valueOf(getColor(R.color.isu_cardinal)));
        mine.setMinHeight(dp(48)); tools.addView(mine);
        LinearLayout sortRow = new LinearLayout(this); sortRow.setGravity(Gravity.CENTER_VERTICAL); tools.addView(sortRow);
        TextView sortLabel = label(sortRow, "SORT BY", 11);
        sortLabel.setTypeface(null, Typeface.BOLD); sortLabel.setTextColor(Color.rgb(114,105,100));
        order = new Spinner(this);
        order.setContentDescription("Sort by name"); order.setMinimumHeight(dp(48));
        order.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.isu_cardinal_dark)));
        order.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Name: A–Z", "Name: Z–A"}));
        sortRow.addView(order, new LinearLayout.LayoutParams(0, -2, 1));
        actionButton(sortRow, "Refresh", () -> { if (!busy) load(); }, 2);
        status = label(content, "Loading…", 13);
        status.setTextColor(Color.rgb(100,91,84)); status.setPadding(dp(2), dp(16), dp(2), dp(14));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        if (orgId > 0) {
            LinearLayout membership = surface(content, 18, 16);
            TextView membershipTitle = label(membership, "Be part of this community", 17);
            membershipTitle.setTypeface(null, Typeface.BOLD);
            TextView membershipHint = label(membership, "Manage your membership here.", 13);
            membershipHint.setTextColor(Color.rgb(100,91,84)); membershipHint.setPadding(0,dp(5),0,dp(10));
            actionButton(membership, "Join organization", () -> {
                if (ready && myRole.isEmpty()) mutate(Request.Method.POST,
                        "/orgs/" + orgId + "/members", json("userId", userId));
                else if (ready) message("You are already a member.");
            }, 0);
            actionButton(membership, "Leave organization", () -> {
                if (!ready || myRole.isEmpty()) return;
                if (!OrganizationPermissions.leaves(myRole)) { message("This role cannot leave. Owners must transfer ownership first."); return; }
                confirm("Leave " + orgName + "?", () -> mutate(Request.Method.DELETE,
                        "/orgs/" + orgId + "/members/" + userId + "?actorId=" + userId, null));
            }, 2);
        }
        cards = new LinearLayout(this); cards.setOrientation(LinearLayout.VERTICAL);
        content.addView(cards); items.clear(); ready = false; myRole = ""; loadError = ""; loadWarning = "";
        order.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { render(); }
            public void onNothingSelected(AdapterView<?> parent) { }
        });
        mine.setOnCheckedChangeListener((v, checked) -> render());
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            public void onTextChanged(CharSequence s, int st, int before, int count) { render(); }
            public void afterTextChanged(Editable s) { }
        });
    }

    private void load() {
        if (busy) return;
        VolleySingleton.getInstance(this).getRequestQueue().cancelAll(reads);
        mine.setEnabled(true);
        loadError = ""; loadWarning = "";
        ready = false; cards.removeAllViews(); items.clear();
        status.setText("Loading…");
        String path = orgId == 0 ? "/orgs" : "/orgs/" + orgId + "/members";
        get(path, body -> {
            try {
                JSONArray rows = new JSONArray(body);
                for (int i = 0; i < rows.length(); i++) items.add(rows.getJSONObject(i));
                if (orgId == 0) {
                    // Separate endpoint avoids mistaking a failed membership lookup for no memberships.
                    get("/users/" + userId + "/org-memberships", memberships -> {
                        try {
                            JSONArray joined = new JSONArray(memberships);
                            for (JSONObject org : items) {
                                org.put("memberRole", "");
                                for (int i = 0; i < joined.length(); i++) {
                                    JSONObject m = joined.getJSONObject(i);
                                    if (m.getLong("orgId") == org.getLong("id"))
                                        org.put("memberRole", m.getString("role"));
                                }
                            }
                            ready = true; render();
                        } catch (Exception e) { fail("The membership response has an unexpected format."); }
                    }, () -> {
                        // Organization browsing still works without the membership endpoint.
                        ready = false;
                        mine.setChecked(false);
                        loadWarning = "Your memberships are unavailable; My organizations cannot be filtered yet.";
                        mine.setEnabled(false);
                        render();
                    });
                } else {
                    myRole = "";
                    for (JSONObject m : items) if (m.getLong("userId") == userId) myRole = m.getString("role");
                    ready = true; render();
                }
            } catch (Exception e) { fail("The server response has an unexpected format. Tap Refresh to retry."); }
        }, () -> fail(orgId == 0 ? "Could not load organizations. Tap Refresh to retry."
                : "Membership service unavailable. Join, leave, and role changes require the organization membership API. Tap Refresh to retry."));
    }

    private void render() {
        if (cards == null) return;
        cards.removeAllViews();
        if (!loadError.isEmpty()) { status.setText(loadError); return; }
        if (!ready && loadWarning.isEmpty()) { status.setText("Loading…"); return; }
        String query = search.getText().toString();
        int shown = 0;
        String nameKey = orgId == 0 ? "name" : "userName";
        List<JSONObject> ordered = new ArrayList<>(items);
        ordered.sort((a, b) -> OrganizationSearch.compareNames(a.optString(nameKey), b.optString(nameKey),
                order.getSelectedItemPosition() == 1));
        for (JSONObject item : ordered) {
            String name = item.optString(orgId == 0 ? "name" : "userName", "Unnamed");
            String role = item.optString(orgId == 0 ? "memberRole" : "role", "");
            String description = item.optString("description", "");
            if (!OrganizationSearch.matches(name, query)) continue;
            if (mine.isChecked() && (orgId == 0 ? role.isEmpty() : !OrganizationPermissions.manages(role))) continue;
            shown++;
            LinearLayout card = surface(cards, 20, 18);
            LinearLayout identity = new LinearLayout(this); identity.setGravity(Gravity.CENTER_VERTICAL); card.addView(identity);
            TextView monogram = new TextView(this);
            String trimmed = name.trim();
            monogram.setText(trimmed.isEmpty() ? "C" : trimmed.substring(0, trimmed.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT));
            monogram.setTextSize(22); monogram.setTypeface(null, Typeface.BOLD); monogram.setGravity(Gravity.CENTER);
            monogram.setTextColor(getColor(R.color.isu_cardinal_dark));
            monogram.setBackground(shape(getColor(R.color.isu_cream), getColor(R.color.isu_gold), 14));
            identity.addView(monogram, new LinearLayout.LayoutParams(dp(50), dp(50)));
            LinearLayout heading = new LinearLayout(this); heading.setOrientation(LinearLayout.VERTICAL);
            heading.setPadding(dp(14),0,0,0); identity.addView(heading, new LinearLayout.LayoutParams(0,-2,1));
            TextView tag = label(heading, orgId == 0 ? "CAMPUS ORGANIZATION" : "COMMUNITY MEMBER", 10);
            tag.setTextColor(getColor(R.color.isu_cardinal)); tag.setLetterSpacing(0.08f); tag.setTypeface(null,Typeface.BOLD);
            TextView nameLabel = label(heading, name, 19); nameLabel.setTypeface(null,Typeface.BOLD);
            ViewCompat.setAccessibilityHeading(nameLabel, true);
            if (orgId == 0) {
                TextView about = label(card, description.isEmpty() ? "Connect with this campus community and explore its members." : description, 14);
                about.setTextColor(Color.rgb(100,91,84)); about.setPadding(0,dp(14),0,dp(6));
            } else {
                badge(card, role);
            }
            if (orgId == 0) {
                if (!role.isEmpty()) badge(card, "JOINED · " + role);
                Button open = actionButton(card, "Explore organization  →", () -> { }, 0);
                open.setContentDescription("View " + name + " and its members");
                open.setOnClickListener(v -> {
                    if (busy) return;
                    long id = item.optLong("id");
                    if (id <= 0) { message("This organization has no valid ID. Refresh and try again."); return; }
                    orgId = id; orgName = name; build(); load();
                });
            } else {
                Button details = actionButton(card, "Membership details", () -> { }, 1);
                details.setContentDescription("Membership details for " + name);
                details.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(name)
                        .setMessage("Organization: " + orgName + "\nRole: " + role
                                + "\nJoined: " + item.optString("joinedAt", "Not provided"))
                        .setPositiveButton("OK", null).show());
                if (OrganizationPermissions.changesRole(myRole, role)) {
                    Button edit = actionButton(card, "Change role", () -> { }, 0);
                    edit.setContentDescription("Change role for " + name);
                    edit.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Role for " + name)
                            .setItems(new String[]{"MEMBER", "ADMIN"}, (d, which) -> mutate(Request.Method.PUT,
                                    "/orgs/" + orgId + "/members/" + item.optLong("userId") + "?actorId=" + userId,
                                    json("role", which == 0 ? "MEMBER" : "ADMIN"))).show());
                }
                if (OrganizationPermissions.removes(myRole, role, userId, item.optLong("userId"))) {
                    Button remove = actionButton(card, "Remove member", () -> { }, 2);
                    remove.setContentDescription("Remove " + name + " from organization");
                    remove.setOnClickListener(v -> confirm("Remove " + name + "?", () -> mutate(Request.Method.DELETE,
                            "/orgs/" + orgId + "/members/" + item.optLong("userId") + "?actorId=" + userId, null)));
                }
            }
        }
        if (shown == 0) {
            LinearLayout empty = surface(cards, 20, 22);
            TextView title = label(empty, "No matches yet", 19); title.setTypeface(null, Typeface.BOLD);
            TextView help = label(empty, "Try a different name or turn off your filter to see more.", 14);
            help.setTextColor(Color.rgb(100,91,84)); help.setPadding(0,dp(8),0,0);
        }
        status.setText("Showing " + shown + " of " + items.size() + (orgId == 0 ? " organizations" : " members")
                + (orgId > 0 ? " · Your role: " + (myRole.isEmpty() ? "Not a member" : myRole) : "")
                + (loadWarning.isEmpty() ? "" : "\n" + loadWarning)
                + (shown == 0 ? "\nNo matches. Try clearing your filters." : ""));
    }

    private interface Body { void receive(String body); }
    private void get(String path, Body done, Runnable error) {
        StringRequest request = new StringRequest(Request.Method.GET, BackendConfig.BASE_URL + path,
                body -> { if (!isDestroyed()) { readError = ""; done.receive(body); } }, e -> {
                    if (!isDestroyed()) {
                        int code = e.networkResponse == null ? 0 : e.networkResponse.statusCode;
                        readError = code == 0 ? "Check your network connection."
                                : code == 403 || code == 401 ? "The server denied access. Sign in again or check your permissions."
                                : code == 404 ? "The requested service or organization was not found (HTTP 404)."
                                : "Server returned HTTP " + code + ".";
                        error.run();
                    }
                });
        request.setTag(reads); request.setShouldCache(false);
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
    private void mutate(int method, String path, JSONObject body) {
        if (busy || !ready) return;
        busy = true; enable(page, false); status.setText("Saving…");
        StringRequest request = new StringRequest(method, BackendConfig.BASE_URL + path,
                response -> { if (isDestroyed()) return; busy = false; enable(page, true); message("Membership updated."); load(); },
                e -> {
                    if (isDestroyed()) return;
                    busy = false; enable(page, true);
                    int code = e.networkResponse == null ? 0 : e.networkResponse.statusCode;
                    ready = false;
                    loadError = code == 0 ? "Connection interrupted. Refresh to check whether the change saved before retrying."
                            : "Change failed (HTTP " + code + "). Refresh to check your membership and permissions.";
                    cards.removeAllViews(); status.setText(loadError);
                }) {
            @Override public byte[] getBody() { return body == null ? null : body.toString().getBytes(StandardCharsets.UTF_8); }
            @Override public String getBodyContentType() { return "application/json; charset=utf-8"; }
        };
        request.setShouldCache(false); request.setRetryPolicy(new DefaultRetryPolicy(15000, 0, 1));
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
    private JSONObject json(String key, Object value) {
        JSONObject body = new JSONObject(); try { body.put(key, value); } catch (Exception ignored) { } return body;
    }
    private void fail(String text) {
        ready = false; items.clear(); cards.removeAllViews();
        loadError = text + (readError.isEmpty() ? "" : "\n" + readError);
        status.setText(loadError);
    }
    private void confirm(String text, Runnable action) {
        if (busy) return;
        new AlertDialog.Builder(this).setMessage(text).setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (d, which) -> action.run()).show();
    }
    private void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private TextView label(LinearLayout parent, String text, int size) {
        TextView view = new TextView(this); view.setText(text); view.setTextSize(size); view.setTextColor(getColor(R.color.cyfeed_text)); parent.addView(view); return view;
    }
    private GradientDrawable shape(int fill, int stroke, int radius) {
        GradientDrawable shape = new GradientDrawable(); shape.setColor(fill); shape.setCornerRadius(dp(radius));
        if (stroke != Color.TRANSPARENT) shape.setStroke(dp(1), stroke);
        return shape;
    }
    private LinearLayout surface(LinearLayout parent, int radius, int padding) {
        LinearLayout view = new LinearLayout(this); view.setOrientation(LinearLayout.VERTICAL);
        view.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        view.setBackground(shape(Color.WHITE, Color.rgb(236,226,208), radius)); view.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,-2);
        params.setMargins(dp(1),dp(1),dp(1),dp(14)); parent.addView(view,params); return view;
    }
    private void badge(LinearLayout parent, String value) {
        TextView badge = label(parent, value, 11); badge.setTypeface(null,Typeface.BOLD);
        badge.setTextColor(getColor(R.color.isu_cardinal_dark)); badge.setPadding(dp(10),dp(7),dp(10),dp(7));
        badge.setBackground(shape(getColor(R.color.isu_cream),Color.TRANSPARENT,20));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2,-2); params.setMargins(0,dp(12),0,dp(4)); badge.setLayoutParams(params);
    }
    /** style: 0 cardinal primary, 1 gold secondary, 2 transparent text action. */
    private Button actionButton(LinearLayout parent, String text, Runnable action, int style) {
        Button button = new Button(this); button.setText(text); button.setAllCaps(false); button.setTextSize(14);
        button.setTypeface(null,Typeface.BOLD); button.setMinHeight(dp(48)); button.setMinimumHeight(dp(48));
        button.setPadding(dp(14),0,dp(14),0);
        int fill = style == 0 ? getColor(R.color.isu_cardinal) : style == 1 ? getColor(R.color.isu_gold) : Color.TRANSPARENT;
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x227A0C1E),shape(fill,Color.TRANSPARENT,12),shape(Color.WHITE,Color.TRANSPARENT,12)));
        button.setTextColor(style == 0 ? Color.WHITE : getColor(R.color.isu_cardinal_dark));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(parent.getOrientation() == LinearLayout.HORIZONTAL ? -2 : -1, -2);
        params.setMargins(0,dp(8),0,0); parent.addView(button,params);
        button.setOnClickListener(v -> action.run()); return button;
    }
    private void enable(View view, boolean enabled) {
        view.setEnabled(enabled);
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) enable(group.getChildAt(i), enabled);
        }
    }
}

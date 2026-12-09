package com.example.androidexample;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * This the My Group Screen that i'm making it opens from the profile page.
 * You can see gorups you joined, leave a group and open group chat
 * Also you can join groups and make a brand new group.
 */
public class MyGroupsActivity extends AppCompatActivity {
    private int userId;

    private String userName = "";

    private LinearLayout myGroupsContainer;

    private LinearLayout discoverContainer;

    private TextView statusText;

    private final Set<Long> joinedIds = new HashSet<>();

    // onCreate runs one time, when the screen first opens
    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);

        // Show the screen design we made (activity_my_groups.xml)
        setContentView(R.layout.activity_my_groups);
        AppInsets.apply(this);

        // The profile page sends us who is logged in. -1 on google means nobody apparently
        userId = getIntent().getIntExtra("userId", -1);
        if (userId <= 0){
            finish();
            return;
        }

        // Connect the Java names to the things on screen
        myGroupsContainer = findViewById(R.id.my_groups_container);
        discoverContainer = findViewById(R.id.discover_container);
        statusText = findViewById(R.id.groups_status_text);

        // Back button closes the screen
        findViewById(R.id.groups_back_button).setOnClickListener(v -> finish());

        // Create group button opens the "make a group" pop-up
        findViewById(R.id.create_group_button).setOnClickListener(v -> showCreateDialog());

        // Start loading data from the backend
        loadUserName();
        loadMyGroups();
    }

    @Override
    protected void onResume(){
        super.onResume();
        loadMyGroups();
    }

    private String base() {return BackendConfig.BASE_URL;}

    private void loadUserName() {
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, base() + "/users/" + userId, null, r -> userName = r.optString("name", "User"), err -> {
        });
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private void loadMyGroups() {
        statusText.setText("Loading...");
        JsonArrayRequest req = new JsonArrayRequest(Request.Method.GET,
                base() + "/groups/user/" + userId, null,
                arr -> {
                    myGroupsContainer.removeAllViews();
                    joinedIds.clear();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject g = arr.optJSONObject(i);
                        if (g == null) continue;
                        joinedIds.add(g.optLong("id"));
                        myGroupsContainer.addView(buildCard(g, true));
                    }
                    if (arr.length() == 0) {
                        myGroupsContainer.addView(makeText("You have not joined any groups yet.", 14, false));
                    }
                    loadAllGroups();
                },
                err -> statusText.setText("Could not load your groups. Is the VPN on?"));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private void loadAllGroups() {
        JsonArrayRequest req = new JsonArrayRequest(Request.Method.GET,
                base() + "/groups", null,
                arr -> {
                    discoverContainer.removeAllViews();
                    int shown = 0;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject g = arr.optJSONObject(i);
                        if (g == null || joinedIds.contains(g.optLong("id"))) continue;
                        discoverContainer.addView(buildCard(g, false));
                        shown++;
                    }
                    if (shown == 0) {
                        discoverContainer.addView(makeText("No other groups to join.", 14, false));
                    }
                    statusText.setText("");
                },
                err -> statusText.setText("Could not load groups."));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private View buildCard(JSONObject g, boolean joined){
        final long groupId = g.optLong("id");
        final String name = g.optString("name");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_event_card);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,0,0, dp(10));
        card.setLayoutParams(lp);

        TextView cat = makeText(g.optString("category", "General").toUpperCase(), 11, true);
        cat.setTextColor(ContextCompat.getColor(this, R.color.isu_cardinal));
        card.addView(cat);
        card.addView(makeText(name, 17, true));
        String desc = g.optString("description", "");
        if (!desc.isEmpty() && !desc.equals("null")) card.addView(makeText(desc, 13, false));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);

        if (joined) {
            Button open = makeButton("Open chat", R.color.isu_cardinal, R.color.white);
            open.setOnClickListener(v -> openChat(groupId));
            Button leave = makeButton("Leave", R.color.isu_gold, R.color.black);
            leave.setOnClickListener(v -> leaveGroup(groupId));
            row.addView(open, weightParams());
            row.addView(leave, weightParams());
            //Added for my posts feature to work!!
            Button posts = makeButton("Posts", R.color.isu_gold, R.color.black);
            posts.setOnClickListener(v -> openPosts(groupId, name));
            row.addView(posts, weightParams());
        } else {
            Button join = makeButton("Join", R.color.isu_cardinal, R.color.white);
            join.setOnClickListener(v -> joinGroup(groupId));
            row.addView(join, weightParams());
        }
        card.addView(row);
        return card;
    }
    // POST /groups/{id}/join/{userId}
    private void joinGroup(long groupId) {
        StringRequest req = new StringRequest(Request.Method.POST,
                base() + "/groups/" + groupId + "/join/" + userId,
                r -> { Toast.makeText(this, "Joined!", Toast.LENGTH_SHORT).show(); loadMyGroups(); },
                err -> Toast.makeText(this, "Could not join.", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    // DELETE /groups/{id}/leave/{userId}
    private void leaveGroup(long groupId) {
        StringRequest req = new StringRequest(Request.Method.DELETE,
                base() + "/groups/" + groupId + "/leave/" + userId,
                r -> { Toast.makeText(this, "Left the group.", Toast.LENGTH_SHORT).show(); loadMyGroups(); },
                err -> Toast.makeText(this, "Could not leave.", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private void openChat(long groupId) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra("userId", userId);
        i.putExtra("groupId", String.valueOf(groupId));
        i.putExtra("username", userName);
        startActivity(i);
}
    private void openPosts(long groupId, String name) {
        Intent i = new Intent(this, GroupPostsActivity.class);
        i.putExtra("userId", userId);
        i.putExtra("groupId", groupId);
        i.putExtra("groupName", name);
        startActivity(i);
    }

    private void showCreateDialog(){
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(10), dp(20), 0);
        final EditText name = new EditText(this);
        name.setHint("Group Name");
        final EditText desc= new EditText(this);
        desc.setHint("Description");
        final EditText cat = new EditText(this);
        cat.setHint("Category (example: Academic)");
        box.addView(name);
        box.addView(desc);
        box.addView(cat);

        new AlertDialog.Builder(this)
                .setTitle("Create Group")
                .setView(box)
                .setPositiveButton("Create", (d, w) -> createGroup(
                        name.getText().toString().trim(),
                        desc.getText().toString().trim(),
                        cat.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void createGroup(String name, String desc, String cat){
        if(name.isEmpty()){
            Toast.makeText(this, "Enter a Group Name.", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONObject body = new JSONObject();
        try{
            body.put("name", name);
            body.put("description", desc);
            body.put("category", cat.isEmpty() ? "General" : cat);
            body.put("creatorId", userId);
        } catch (JSONException e) { return; }
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.POST,
                base() + "/groups", body,
                r -> { Toast.makeText(this, "Group created!", Toast.LENGTH_SHORT).show(); loadMyGroups(); },
                err -> {
                    String msg = "Could not create group.";
                    if (err.networkResponse != null && err.networkResponse.data != null) {
                        try {
                            JSONObject o = new JSONObject(new String(err.networkResponse.data));
                            msg = o.optString("error", msg);
                        } catch (JSONException ignored) { }
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                });
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(req);
    }

    private TextView makeText(String text, int sp, boolean bold){
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(ContextCompat.getColor(this, R.color.cyfeed_text));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        return t;
    }

    private Button makeButton(String text , int bgColor, int textColor){
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(ContextCompat.getColor(this, textColor));
        b.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, bgColor)));
        return b;
    }
    private LinearLayout.LayoutParams weightParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p.setMargins(dp(4), 0, dp(4), 0);
        return p;
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}





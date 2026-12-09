package com.example.androidexample;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;

// Shows the posts of one group and lets the user write a new post.
public class GroupPostsActivity extends AppCompatActivity {

    private int userId;
    private long groupId;
    private LinearLayout postsContainer;
    private TextView statusText;
    private EditText titleInput;
    private EditText contentInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_posts);
        AppInsets.apply(this);

        // Get the user and group that were sent from the My Groups screen
        userId = getIntent().getIntExtra("userId", -1);
        groupId = getIntent().getLongExtra("groupId", -1);
        if (userId <= 0 || groupId <= 0) {
            finish();
            return;
        }

        // Connect the variables to the views in the layout
        postsContainer = findViewById(R.id.posts_container);
        statusText = findViewById(R.id.posts_status);
        titleInput = findViewById(R.id.post_title_input);
        contentInput = findViewById(R.id.post_content_input);

        // Show the group name at the top
        TextView groupName = findViewById(R.id.posts_group_name);
        String name = getIntent().getStringExtra("groupName");
        if (name != null) {
            groupName.setText(name);
        }

        // Back button and Post button
        findViewById(R.id.posts_back).setOnClickListener(v -> finish());
        findViewById(R.id.post_submit_button).setOnClickListener(v -> sendPost());

        loadPosts();
    }

    // Gets all posts of this group from the server and shows them
    private void loadPosts() {
        statusText.setText("Loading posts...");

        String url = BackendConfig.BASE_URL + "/groups/" + groupId + "/posts";
        JsonArrayRequest request = new JsonArrayRequest(Request.Method.GET, url, null,
                response -> {
                    postsContainer.removeAllViews();
                    // go backwards so the newest post is on top
                    for (int i = response.length() - 1; i >= 0; i--) {
                        JSONObject post = response.optJSONObject(i);
                        if (post != null) {
                            showPost(post);
                        }
                    }
                    if (response.length() == 0) {
                        statusText.setText("No posts yet. Write the first one!");
                    } else {
                        statusText.setText(response.length() + " posts");
                    }
                },
                error -> statusText.setText("Could not load posts."));

        request.setShouldCache(false);
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    // Adds one post to the screen
    private void showPost(JSONObject post) {
        String title = post.optString("title", "Untitled");
        String content = post.optString("content", "");

        // the author is a small JSON object inside the post
        String authorName = "Unknown";
        JSONObject author = post.optJSONObject("author");
        if (author != null) {
            authorName = author.optString("name", "Unknown");
        }

        TextView card = new TextView(this);
        card.setText(title + "\n\n" + content + "\n\nby " + authorName);
        card.setTextSize(15);
        card.setBackgroundResource(R.drawable.bg_event_card);
        card.setPadding(40, 30, 40, 30);

        postsContainer.addView(card);

        // a little empty space between posts
        TextView space = new TextView(this);
        space.setHeight(24);
        postsContainer.addView(space);
    }

    // Sends a new post to the server
    private void sendPost() {
        String title = titleInput.getText().toString().trim();
        String content = contentInput.getText().toString().trim();

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "Please enter a title and some text.", Toast.LENGTH_SHORT).show();
            return;
        }

        // The data we send. If the server says no, change these lines.
        JSONObject body = new JSONObject();
        try {
            body.put("title", title);
            body.put("content", content);
            body.put("authorId", userId);
        } catch (Exception e) {
            return;
        }

        String url = BackendConfig.BASE_URL + "/groups/" + groupId + "/posts?userId=" + userId;
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, url, body,
                response -> {
                    // it worked: clear the boxes and reload the list
                    titleInput.setText("");
                    contentInput.setText("");
                    loadPosts();
                },
                error -> {
                    // an empty reply from the server counts as an error here,
                    // so we check the status code (200s mean it worked)
                    if (error.networkResponse != null
                            && error.networkResponse.statusCode >= 200
                            && error.networkResponse.statusCode < 300) {
                        titleInput.setText("");
                        contentInput.setText("");
                        loadPosts();
                    } else {
                        Toast.makeText(this, "Could not post. Try again.", Toast.LENGTH_SHORT).show();
                    }
                });

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
}
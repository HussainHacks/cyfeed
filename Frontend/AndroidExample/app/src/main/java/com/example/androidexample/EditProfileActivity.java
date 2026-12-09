package com.example.androidexample;

/*
 * This file is the EDIT PROFILE SCREEN'S BRAIN.
 * Step 1: When the screen opens, it asks the server for your info (GET).
 * Step 2: It puts your info into the boxes.
 * Step 3: When you tap Save, it sends your new info to the server (PUT).
 * Step 4: After it saves, it closes and returns to the events page.
 */

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import android.content.Intent;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.toolbox.StringRequest;

import android.os.Bundle;
import android.os.Handler;   // ADDED
import android.os.Looper;    // ADDED
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast; // ADDED

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONException;
import org.json.JSONObject;

public class EditProfileActivity extends AppCompatActivity {

    // The pieces of the screen we need to control.
    private EditText editName, editEmail, editPassword, editMajor, editBio;
    private Button btnSave, btnDelete;
    private Button btnMyGroups;
    private boolean requestPending;
    private TextView msgResponse;

    // The address of our real team server (from Const.URL_USERS). We add the user's id on the end.
    private static final String BASE_URL = Const.URL_USERS + "/";


    // Which user are we editing? The login screen tells us.
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        AppInsets.apply(this);

        // Connect our Java variables to the boxes on screen.
        editName = findViewById(R.id.editName);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        editMajor = findViewById(R.id.editMajor);
        editBio = findViewById(R.id.editBio);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDeleteAccount);
        btnDelete.setEnabled(false);
        msgResponse = findViewById(R.id.msgResponse);

        // Ask the login screen which user logged in. If it didn't say, use user 1.
        userId = getIntent().getIntExtra("userId", -1);
        if (userId <= 0) {
            btnSave.setEnabled(false);
            msgResponse.setText("No signed-in account. Return to login.");
            return;
        }
        btnDelete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Delete your account?")
                .setMessage("This permanently deletes your account. You cannot undo this action.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete account", (dialog, which) -> deleteAccount())
                .show());

        // Fill the boxes with the user's current info.
        loadUser();

        // My groups button opens the My Groups screen
        btnMyGroups = findViewById(R.id.my_groups_button);
        btnMyGroups.setOnClickListener(v -> {
            Intent groupsIntent = new Intent(EditProfileActivity.this, MyGroupsActivity.class);
            groupsIntent.putExtra("userId", userId);
            startActivity(groupsIntent);
        });

        // When Save is tapped, send the new info to the server.
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveUser();
            }
        });
    }

    /**
     * GET: asks the server for this one user and fills in the boxes.
     */
    private void loadUser() {
        JsonObjectRequest getReq = new JsonObjectRequest(
                Request.Method.GET,
                BASE_URL + userId,
                null,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        btnDelete.setEnabled(true);
                        editName.setText(response.optString("name", ""));
                        editEmail.setText(response.optString("email", ""));
                        editPassword.setText(response.optString("password", ""));
                        editMajor.setText(response.optString("major", ""));
                        editBio.setText(response.optString("bio", ""));
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e("Volley Error", error.toString());
                        msgResponse.setText("Could not load your info. Please try again.");
                    }
                }
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(getReq);
    }

    /**
     * PUT: sends the new info to the server so it updates the database.
     */
    private void saveUser() {
        if (requestPending) return;
        // Put everything from the boxes into one package of info (JSON).
        JSONObject body = new JSONObject();
        try {
            body.put("id", userId);
            body.put("name", editName.getText().toString().trim());
            body.put("email", editEmail.getText().toString().trim());
            body.put("password", editPassword.getText().toString().trim());
            body.put("major", editMajor.getText().toString().trim());
            body.put("bio", editBio.getText().toString().trim());
        } catch (JSONException e) {
            Log.e("EditProfile", "Could not build the request", e);
            msgResponse.setText("Something went wrong. Please try again.");
            return;
        }

        setRequestPending(true);
        JsonObjectRequest putReq = new JsonObjectRequest(
                Request.Method.PUT,
                BASE_URL + userId,
                body,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        msgResponse.setText("Profile saved.");

                        // ADDED: show a quick popup message.
                        Toast.makeText(EditProfileActivity.this,
                                "Profile saved.", Toast.LENGTH_SHORT).show();

                        // ADDED: after a short pause, close this screen.
                        // The home screen opened this one, so closing it
                        // brings you back to the events page.
                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                finish();
                            }
                        }, 800);
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e("Volley Error", error.toString());
                        setRequestPending(false);
                        msgResponse.setText("Could not save. Please try again.");
                    }
                }
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(putReq);
    }

    private void setRequestPending(boolean pending) {
        requestPending = pending;
        btnSave.setEnabled(!pending);
        btnDelete.setEnabled(!pending);
    }

    private void deleteAccount() {
        if (requestPending || userId <= 0) return;
        setRequestPending(true);
        msgResponse.setText("Deleting account…");
        // StringRequest accepts the backend's empty HTTP 204 response.
        StringRequest request = new StringRequest(Request.Method.DELETE, BASE_URL + userId,
                response -> {
                    new SavedEventsStore(this, userId).clearAccount();
                    Toast.makeText(this, "Account deleted.", Toast.LENGTH_LONG).show();
                    Intent login = new Intent(this, LoginActivity.class);
                    login.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(login);
                    finish();
                }, error -> {
                    setRequestPending(false);
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    msgResponse.setText(code == 0
                            ? "No server response. Your account may have been deleted; check before retrying."
                            : "Could not delete account (HTTP " + code + ").");
                });
        request.setRetryPolicy(new DefaultRetryPolicy(15000, 0, 1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
}

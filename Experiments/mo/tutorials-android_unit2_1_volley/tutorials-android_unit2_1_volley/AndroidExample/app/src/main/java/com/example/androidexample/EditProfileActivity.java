package com.example.androidexample;

/*
 * This file is the EDIT PROFILE SCREEN'S BRAIN.
 * Step 1: When the screen opens, it asks the server for your info (GET).
 * Step 2: It puts your info into the boxes.
 * Step 3: When you tap Save, it sends your new info to the server (PUT).
 */

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONException;
import org.json.JSONObject;

public class EditProfileActivity extends AppCompatActivity {

    // The pieces of the screen we need to control.
    private EditText editName, editEmail, editPassword, editMajor, editBio;
    private Button btnSave;
    private TextView msgResponse;

    // The address of our real team server. We add the user's id on the end.
    private static final String BASE_URL = "http://coms-3090-028.class.las.iastate.edu:8080/users/";

    // Which user are we editing? The login screen tells us.
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Connect our Java variables to the boxes on screen.
        editName = findViewById(R.id.editName);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        editMajor = findViewById(R.id.editMajor);
        editBio = findViewById(R.id.editBio);
        btnSave = findViewById(R.id.btnSave);
        msgResponse = findViewById(R.id.msgResponse);

        // Ask the login screen which user logged in. If it didn't say, use user 1.
        userId = getIntent().getIntExtra("userId", 1);

        // Fill the boxes with the user's current info.
        loadUser();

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
                        Log.d("Volley Response", response.toString());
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

        JsonObjectRequest putReq = new JsonObjectRequest(
                Request.Method.PUT,
                BASE_URL + userId,
                body,
                new Response.Listener<JSONObject>() {
                    @Override
                    public void onResponse(JSONObject response) {
                        Log.d("Volley Response", response.toString());
                        msgResponse.setText("Profile saved.");
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Log.e("Volley Error", error.toString());
                        msgResponse.setText("Could not save. Please try again.");
                    }
                }
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(putReq);
    }
}


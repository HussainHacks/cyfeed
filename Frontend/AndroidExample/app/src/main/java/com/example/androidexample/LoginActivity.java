package com.example.androidexample;

/*
 * This file is the LOGIN SCREEN'S BRAIN.
 * It watches for the button tap.
 * When you tap "Log In," it asks the REAL server for ALL the users.
 * Then it checks: does any user match what you typed?
 * If yes -> you're logged in, and we open the Edit Profile screen!
 * If no -> it tells you to try again.
 */

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonArrayRequest;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    // These are the pieces of the screen we need to control.
    private EditText editUsername;
    private EditText editPassword;
    private Button btnLogin;
    private TextView msgResponse;

    // This is the address of our REAL team server (from Const.URL_USERS)
    private static final String URL_USERS = Const.URL_USERS;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // This tells Android which screen (layout) to show.
        setContentView(R.layout.activity_login);
        AppInsets.apply(this);

        // This connects our Java variables to the boxes and button on screen.
        editUsername = findViewById(R.id.editUsername);
        editPassword = findViewById(R.id.editPassword);
        btnLogin = findViewById(R.id.btnLogin);
        msgResponse = findViewById(R.id.msgResponse);
        findViewById(R.id.btnSignup).setOnClickListener(v ->
                startActivity(new Intent(this, SignupActivity.class)));
        String signupName = getIntent().getStringExtra("signupName");
        if (signupName != null) editUsername.setText(signupName);

        // This says: "When the Log In button is tapped, do this."
        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });
    }

    /**
     * This method asks the server for the list of ALL users.
     * Once we get the list back, we check it for a match.
     */
    private void attemptLogin() {
        // Grab whatever the person typed into the two boxes.
        // NOTE: our real server calls this field "name", not "username".
        final String typedName = editUsername.getText().toString().trim();
        final String typedPassword = editPassword.getText().toString().trim();

        // If either box is empty, stop here and ask them to fill it in.
        if (typedName.isEmpty() || typedPassword.isEmpty()) {
            msgResponse.setText("Please enter both name and password.");
            return;
        }

        // This builds a request that asks the server: "send me all the users."
        JsonArrayRequest jsonArrReq = new JsonArrayRequest(
                Request.Method.GET,      // GET means "give me information"
                URL_USERS,               // where to ask
                null,                    // no extra data needed for a GET
                new Response.Listener<JSONArray>() {
                    @Override
                    public void onResponse(JSONArray response) {
                        // This runs when the server answers successfully.
                        checkCredentials(response, typedName, typedPassword);
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        // This runs if something goes wrong (no internet, server down, etc).
                        Log.e("Volley Error", error.toString());
                        msgResponse.setText("Could not reach the server. Please try again.");
                    }
                }) {
            @Override
            public Map<String, String> getHeaders() {
                // Headers are like a little note attached to the request,
                // telling the server what kind of data we understand.
                Map<String, String> headers = new HashMap<>();
                headers.put("Content-Type", "application/json");
                return headers;
            }
        };

        // This actually sends the request off to the server.
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(jsonArrReq);
    }

    /**
     * This method looks through the list of users we got back
     * and checks if any of them match what was typed in.
     */
    private void checkCredentials(JSONArray users, String typedName, String typedPassword) {
        try {
            // Go through the list of users, one at a time.
            for (int i = 0; i < users.length(); i++) {
                JSONObject user = users.getJSONObject(i);

                // Pull out this user's name and password.
                String serverName = user.optString("name", "");
                String serverPassword = user.optString("password", "");

                // Check: does this user match what was typed?
                if (serverName.equals(typedName) && serverPassword.equals(typedPassword)) {
                    msgResponse.setText("Login successful. Welcome, " + serverName + "!");
                    Log.d("Login", "Matched user: " + serverName);

                    // Grab this user's id so the next screen knows who logged in.
                    int userId = user.optInt("id", -1);
                    if (userId <= 0) {
                        msgResponse.setText("Server returned an invalid account ID. Please try again.");
                        return;
                    }

                    // Open the Edit Profile screen and hand it the user's id.
                    Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
                    intent.putExtra("userId", userId);
                    startActivity(intent);
                    return; // Stop looking, we found our match!
                }
            }

            // If we finish the loop and never found a match, tell the user.
            msgResponse.setText("Incorrect name or password.");

        } catch (JSONException e) {
            // This runs if the data from the server was shaped weirdly.
            Log.e("Login", "Error reading user data", e);
            msgResponse.setText("Something went wrong reading the server response.");
        }
    }
}

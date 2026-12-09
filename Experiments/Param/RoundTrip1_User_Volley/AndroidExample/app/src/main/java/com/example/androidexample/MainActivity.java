package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.android.volley.Request;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    // The emulator uses 10.0.2.2 to reach Mockoon running on this Mac.
    private static final String USERS_URL = "http://10.0.2.2:3001/users";

    private EditText nameInput;
    private EditText emailInput;
    private EditText userIdInput;
    private TextView responseText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        nameInput = findViewById(R.id.name_input);
        emailInput = findViewById(R.id.email_input);
        userIdInput = findViewById(R.id.user_id_input);
        responseText = findViewById(R.id.response_text);
        Button signupButton = findViewById(R.id.signup_button);
        Button deleteButton = findViewById(R.id.delete_button);

        signupButton.setOnClickListener(view -> createUser());
        deleteButton.setOnClickListener(view -> deleteUser());
    }

    private void createUser() {
        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty()) {
            responseText.setText("Enter both a name and email.");
            return;
        }

        JSONObject requestBody = new JSONObject();
        try {
            requestBody.put("name", name);
            requestBody.put("email", email);
        } catch (JSONException error) {
            responseText.setText("Could not create the request body.");
            return;
        }

        responseText.setText("Creating user...");
        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.POST,
                USERS_URL,
                requestBody,
                response -> {
                    userIdInput.setText(response.optString("id", "1"));
                    responseText.setText("POST success: " + response);
                },
                error -> responseText.setText("POST failed: " + errorMessage(error))
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    private void deleteUser() {
        String userId = userIdInput.getText().toString().trim();
        if (userId.isEmpty()) {
            responseText.setText("Enter a user ID to delete.");
            return;
        }

        responseText.setText("Deleting user...");
        StringRequest request = new StringRequest(
                Request.Method.DELETE,
                USERS_URL + "/" + userId,
                response -> responseText.setText("DELETE success for user " + userId
                        + (response.isEmpty() ? "" : ": " + response)),
                error -> responseText.setText("DELETE failed: " + errorMessage(error))
        );

        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }

    private String errorMessage(VolleyError error) {
        if (error.networkResponse != null) {
            return "HTTP " + error.networkResponse.statusCode;
        }
        return error.getMessage() == null ? "Could not reach Mockoon" : error.getMessage();
    }
}

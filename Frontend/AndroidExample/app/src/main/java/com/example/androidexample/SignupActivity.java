package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.Request;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.toolbox.JsonObjectRequest;
import org.json.JSONObject;
import org.json.JSONException;

/** Creates a user using the shared backend's POST /users contract. */
public class SignupActivity extends AppCompatActivity {
    private EditText name, email, password, confirmation;
    private Button submit;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_signup);
        AppInsets.apply(this);
        name = findViewById(R.id.signupName);
        email = findViewById(R.id.signupEmail);
        password = findViewById(R.id.signupPassword);
        confirmation = findViewById(R.id.signupConfirmation);
        submit = findViewById(R.id.signupSubmit);
        status = findViewById(R.id.signupStatus);
        submit.setOnClickListener(v -> createAccount());
        findViewById(R.id.signupBack).setOnClickListener(v -> finish());
    }

    private void createAccount() {
        String userName = name.getText().toString().trim();
        String address = email.getText().toString().trim();
        String secret = password.getText().toString();
        if (userName.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(address).matches()
                || secret.isEmpty()) {
            status.setText("Enter a name, valid email, and password.");
            return;
        }
        if (!secret.equals(confirmation.getText().toString())) {
            status.setText("Passwords do not match.");
            return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("name", userName);
            body.put("email", address);
            body.put("password", secret);
            body.put("major", "");
            body.put("bio", "");
        } catch (JSONException e) {
            status.setText("Could not prepare account information.");
            return;
        }
        submit.setEnabled(false);
        status.setText("Creating account…");
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST,
                Const.URL_USERS, body, response -> {
                    submit.setEnabled(true);
                    Intent login = new Intent(this, LoginActivity.class);
                    login.putExtra("signupName", userName);
                    login.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                    startActivity(login);
                    finish();
                }, error -> {
                    submit.setEnabled(true);
                    int code = error.networkResponse == null ? 0 : error.networkResponse.statusCode;
                    status.setText(code == 0
                            ? "No response from server. Check whether your account was created before retrying."
                            : "Account creation failed (HTTP " + code + ").");
                });
        // Avoid repeating a non-idempotent creation request after a timeout.
        request.setRetryPolicy(new DefaultRetryPolicy(15000, 0, 1));
        VolleySingleton.getInstance(getApplicationContext()).addToRequestQueue(request);
    }
}

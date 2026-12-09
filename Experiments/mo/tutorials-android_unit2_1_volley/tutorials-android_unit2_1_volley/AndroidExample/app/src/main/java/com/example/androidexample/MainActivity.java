package com.example.androidexample;

/*
    MAINACTIVITY - This is the "menu" screen of the app.
    -----------------------------------------------------
    Think of this screen like a game menu with buttons.
    Each button takes you to a different mini-example:
    - String Request: asks the internet for some plain text
    - JSON Object Request: asks the internet for one "package" of info
    - JSON Array Request: asks the internet for a whole list of "packages"
    - Image Request: asks the internet for a picture
    - Login: lets you type a username and password to log in

    This screen doesn't actually talk to the internet itself -
    it just decides which screen to open when you tap a button,
    kind of like a hallway with doors.
*/


import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    // Declare button variables
    private Button strBtn, jsonObjBtn, jsonArrBtn, imgBtn, loginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Set the UI layout for the activity

        // Initialize buttons by finding them using their IDs from XML layout
        strBtn = findViewById(R.id.btnStringRequest);
        jsonObjBtn = findViewById(R.id.btnJsonObjRequest);
        jsonArrBtn = findViewById(R.id.btnJsonArrRequest);
        imgBtn = findViewById(R.id.btnImageRequest);
        loginBtn = findViewById(R.id.btnLoginRequest);

        /* Set click listeners for each button */
        strBtn.setOnClickListener(this);
        jsonObjBtn.setOnClickListener(this);
        jsonArrBtn.setOnClickListener(this);
        imgBtn.setOnClickListener(this);
        loginBtn.setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId(); // Get the ID of the clicked button

        // Check which button was clicked and start the corresponding activity
        if (id == R.id.btnStringRequest) {
            startActivity(new Intent(MainActivity.this, StringReqActivity.class));
        } else if (id == R.id.btnJsonObjRequest) {
            startActivity(new Intent(MainActivity.this, JsonObjReqActivity.class));
        } else if (id == R.id.btnJsonArrRequest) {
            startActivity(new Intent(MainActivity.this, JsonArrReqActivity.class));
        } else if (id == R.id.btnImageRequest) {
            startActivity(new Intent(MainActivity.this, ImageReqActivity.class));
        } else if (id == R.id.btnLoginRequest) {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
        }
    }
}
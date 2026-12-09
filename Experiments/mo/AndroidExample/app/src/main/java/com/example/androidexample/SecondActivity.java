package com.example.androidexample;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

// This is the SECOND screen of the app.
// It shows the event details after the user submits them on the first screen.
// Screen 2 logic: receives event data from Screen 1 and displays it, styled in red.
public class SecondActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Tell this screen to use the activity_second.xml layout file
        setContentView(R.layout.activity_second);

        // Get the "envelope" (Intent) that was used to open this screen.
        // This envelope was packed by MainActivity with the event info.
        Intent intent = getIntent();

        // Pull the event name and event type out of the envelope.
        // The labels ("EXTRA_EVENT_NAME", "EXTRA_EVENT_TYPE") must match
        // exactly what MainActivity used when it packed the envelope.
        String eventName = intent.getStringExtra("EXTRA_EVENT_NAME");
        String eventType = intent.getStringExtra("EXTRA_EVENT_TYPE");

        // Find the TextView in activity_second.xml so we can control it from code.
        TextView resultText = findViewById(R.id.result_text);

        // CRITERION 7 - Dynamic text:
        // Set the text at runtime using the real data the user entered,
        // instead of writing a fixed message directly in the XML file.
        resultText.setText(eventName + " (" + eventType + ")");

        // CRITERION 5 - Visual styling:
        // Change the text color in code (Iowa State cardinal red).
        resultText.setTextColor(Color.parseColor("#C8102E"));    }
}
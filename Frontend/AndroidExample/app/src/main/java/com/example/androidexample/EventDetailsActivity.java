package com.example.androidexample;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Displays the event selected on the homepage. */
public class EventDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        TextView nameText = findViewById(R.id.event_details_name);
        TextView categoryText = findViewById(R.id.event_details_category);
        TextView locationText = findViewById(R.id.event_details_location);
        TextView capacityText = findViewById(R.id.event_details_capacity);

        String name = getIntent().getStringExtra(HomeActivity.EXTRA_EVENT_NAME);
        String category = getIntent().getStringExtra(HomeActivity.EXTRA_EVENT_CATEGORY);
        String location = getIntent().getStringExtra(HomeActivity.EXTRA_EVENT_LOCATION);
        int capacity = getIntent().getIntExtra(HomeActivity.EXTRA_EVENT_CAPACITY, 0);

        nameText.setText(name);
        categoryText.setText(category);
        locationText.setText("Location: " + location);
        capacityText.setText(capacity > 0 ? "Capacity: " + capacity : "Open attendance");
    }
}

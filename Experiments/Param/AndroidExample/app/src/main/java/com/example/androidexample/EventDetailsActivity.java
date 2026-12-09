package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.widget.TextView;

public class EventDetailsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        TextView titleText = findViewById(R.id.details_title_text);
        TextView categoryText = findViewById(R.id.details_category_text);
        TextView foodText = findViewById(R.id.details_food_text);

        String eventTitle = getIntent().getStringExtra(MainActivity.EXTRA_EVENT_TITLE);
        String category = getIntent().getStringExtra(MainActivity.EXTRA_EVENT_CATEGORY);
        boolean hasFreeFood = getIntent().getBooleanExtra(
                MainActivity.EXTRA_HAS_FREE_FOOD, false);

        titleText.setText(eventTitle);
        categoryText.setText("Category: " + category);

        if (hasFreeFood) {
            foodText.setText("Free food available!");
        } else {
            foodText.setText("No free food listed");
        }
    }
}

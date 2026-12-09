package com.example.androidexample;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

/*

1. To run this project, open the directory "Android Example", otherwise it may not recognize the file structure properly

2. Ensure you are using a compatible version of gradle, to do so you need to check 2 files.

    AndroidExample/Gradle Scripts/build.gradle
    Here, you will have this block of code. Ensure it is set to a compatible version,
    in this case 9.3.2 should be sufficient:
        plugins {
            id 'com.android.application' version '9.3.2' apply false
        }

    Gradle Scripts/gradle-wrapper.properties

3. This file is what actually determines the Gradle version used, 9.5.0 should be sufficient.
    "distributionUrl=https\://services.gradle.org/distributions/gradle-9.5.0-bin.zip" ---Edit the version if needed

4. You might be instructed by the plugin manager to upgrade plugins, accept it and you may execute the default selected options.

5. Press "Sync project with gradle files" located at the top right of Android Studio,
   once this is complete you will be able to run the app

   This version is compatible with both JDK 17 and 21. The Java version you want to use can be
   altered in Android Studio->Settings->Build, Execution, Deployment->Build Tools->Gradle

 */

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_EVENT_TITLE = "EVENT_TITLE";
    public static final String EXTRA_EVENT_CATEGORY = "EVENT_CATEGORY";
    public static final String EXTRA_HAS_FREE_FOOD = "HAS_FREE_FOOD";

    private EditText eventTitleInput;
    private Spinner categorySpinner;
    private Switch freeFoodSwitch;
    private TextView statusText;
    private Button detailsButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Connect each Java variable to a view from activity_main.xml.
        eventTitleInput = findViewById(R.id.event_title_input);
        categorySpinner = findViewById(R.id.category_spinner);
        freeFoodSwitch = findViewById(R.id.free_food_switch);
        Button previewButton = findViewById(R.id.preview_button);
        statusText = findViewById(R.id.status_text);
        detailsButton = findViewById(R.id.details_button);

        // Run this code whenever the user presses the Preview Event button.
        previewButton.setOnClickListener(view -> previewEvent());
        detailsButton.setOnClickListener(view -> openEventDetails());
    }

    private void previewEvent() {
        // Read the current values entered or selected by the user.
        String eventTitle = eventTitleInput.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();
        boolean hasFreeFood = freeFoodSwitch.isChecked();

        // Do not create a preview when the required title is empty.
        if (eventTitle.isEmpty()) {
            eventTitleInput.setError("Event title is required");
            statusText.setText("Please enter an event title.");
            detailsButton.setEnabled(false);
            return;
        }

        eventTitleInput.setError(null);

        String foodMessage;
        if (hasFreeFood) {
            foodMessage = "Free food available";
        } else {
            foodMessage = "No free food listed";
        }

        // Change this TextView at runtime using the user's input.
        String previewMessage = eventTitle + " | " + category + " | " + foodMessage;
        statusText.setText(previewMessage);
        detailsButton.setEnabled(true);
    }

    private void openEventDetails() {
        String eventTitle = eventTitleInput.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();
        boolean hasFreeFood = freeFoodSwitch.isChecked();

        Intent intent = new Intent(MainActivity.this, EventDetailsActivity.class);
        intent.putExtra(EXTRA_EVENT_TITLE, eventTitle);
        intent.putExtra(EXTRA_EVENT_CATEGORY, category);
        intent.putExtra(EXTRA_HAS_FREE_FOOD, hasFreeFood);
        startActivity(intent);
    }
}

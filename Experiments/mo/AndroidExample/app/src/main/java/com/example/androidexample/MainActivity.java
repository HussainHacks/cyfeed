package com.example.androidexample;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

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



// This is the FIRST screen of the app.
// It lets the user create an event and post it, moving them to SecondActivity.
// Screen 1 logic: reads event name/type, enables button when valid, sends data to Screen 2.
public class MainActivity extends AppCompatActivity {

    private EditText eventNameEditText;
    private Spinner eventTypeSpinner;
    private Button postEventButton;
    private TextView errorText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Connect Java variables to the actual widgets in activity_main.xml
        // CRITERION 1 - Text input
        eventNameEditText = findViewById(R.id.event_name_edit_text);
        // CRITERION 2 - Selection input (Spinner)
        eventTypeSpinner = findViewById(R.id.event_type_spinner);
        postEventButton = findViewById(R.id.post_event_button);
        errorText = findViewById(R.id.error_text);

        // Hide the error message at first
        errorText.setVisibility(TextView.GONE);

        // Fill the Spinner with event type options
        String[] types = {"Sports", "Study", "Social"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types);
        eventTypeSpinner.setAdapter(adapter);

        // CRITERION 6 - Conditional behavior:
        // Watch the EditText as the user types.
        // Enable the button and hide the error only if there's real text.
        eventNameEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.toString().trim().length() > 0;
                postEventButton.setEnabled(hasText);
                errorText.setVisibility(hasText ? TextView.GONE : TextView.VISIBLE);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // CRITERION 3 - Event handling:
        // This code runs when the user taps the "Post Event" button.
        postEventButton.setOnClickListener(v -> {
            String eventName = eventNameEditText.getText().toString().trim();
            String eventType = eventTypeSpinner.getSelectedItem().toString();

            // CRITERION 8 - Navigation with data:
            // Package the event info into an Intent "envelope" and open SecondActivity.
            Intent intent = new Intent(MainActivity.this, SecondActivity.class);
            intent.putExtra("EXTRA_EVENT_NAME", eventName);
            intent.putExtra("EXTRA_EVENT_TYPE", eventType);
            startActivity(intent);
        });
    }
}
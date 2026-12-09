package com.example.androidexample;

/**
 * Single source of truth for the backend address used by the Android app.
 * Team remote server used for frontend/backend integration and demonstrations.
 */
public final class BackendConfig {

    public static final String BASE_URL =
            "http://coms-3090-028.class.las.iastate.edu:8080";

    private BackendConfig() {
        // Utility class.
    }
}

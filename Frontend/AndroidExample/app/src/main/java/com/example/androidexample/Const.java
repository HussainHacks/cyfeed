package com.example.androidexample;

/**
 * Central Server Configuration Constants
 * Allows easy switching between local emulator (http://10.0.2.2:8080) and remote server backend.
 */
public class Const {
    // Central backend base URL referencing team remote server (BackendConfig.BASE_URL)
    public static final String BASE_URL = BackendConfig.BASE_URL;

    public static final String URL_USERS = BASE_URL + "/users";
    public static final String URL_EVENTS = BASE_URL + "/events";

}

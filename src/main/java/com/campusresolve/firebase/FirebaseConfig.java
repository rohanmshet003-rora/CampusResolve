package com.campusresolve.firebase;

/**
 * Holds public client configuration for the CampusResolve Firebase project (Spark free plan).
 * Values are loaded from environment variables (see .env.example); no Admin SDK credentials are used.
 */
public final class FirebaseConfig {
    public static final String PROJECT_ID = envOrDefault("FIREBASE_PROJECT_ID", "");
    public static final String API_KEY = envOrDefault("FIREBASE_API_KEY", "");
    public static final String AUTH_DOMAIN = envOrDefault("FIREBASE_AUTH_DOMAIN", "");
    public static final String APP_ID = envOrDefault("FIREBASE_APP_ID", "");

    public static final String AUTH_BASE_URL = "https://identitytoolkit.googleapis.com/v1";
    public static final String TOKEN_REFRESH_URL = "https://securetoken.googleapis.com/v1/token";
    public static final String FIRESTORE_BASE_URL =
            "https://firestore.googleapis.com/v1/projects/" + PROJECT_ID + "/databases/(default)/documents";

    private FirebaseConfig() {
    }

    private static String envOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value != null && !value.isBlank()) ? value.trim() : defaultValue;
    }
}
